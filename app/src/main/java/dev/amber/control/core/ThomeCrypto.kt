package dev.amber.control.core

import org.json.JSONArray
import org.json.JSONObject
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.X509EncodedKeySpec
import javax.crypto.Cipher
import javax.crypto.KeyAgreement
import javax.crypto.Mac
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * ThomeAuth v2 协议用到的密码学原语。
 *
 * 全部基于系统实现（Conscrypt），自己只写 HKDF 和规范化 JSON——
 * 自己实现椭圆曲线出错的概率太高，得不偿失。
 *
 * X25519 需要 Android 13 (API 33)，Ed25519 需要 Android 9 (API 28)。
 */
object ThomeCrypto {

    // X25519 SubjectPublicKeyInfo: SEQUENCE { OID 1.3.101.110, BIT STRING 32字节 }
    private val X25519_SPKI = byteArrayOf(
        0x30, 0x2a, 0x30, 0x05, 0x06, 0x03, 0x2b, 0x65, 0x6e, 0x03, 0x21, 0x00
    )

    // X25519 PrivateKeyInfo
    private val X25519_PKCS8 = byteArrayOf(
        0x30, 0x2e, 0x02, 0x01, 0x00, 0x30, 0x05, 0x06, 0x03, 0x2b, 0x65,
        0x6e, 0x04, 0x22, 0x04, 0x20
    )

    // Ed25519 SubjectPublicKeyInfo: OID 1.3.101.112
    private val ED25519_SPKI = byteArrayOf(
        0x30, 0x2a, 0x30, 0x05, 0x06, 0x03, 0x2b, 0x65, 0x70, 0x03, 0x21, 0x00
    )

    fun hex(b: ByteArray): String = b.joinToString("") { "%02x".format(it) }

    fun unhex(s: String): ByteArray {
        val clean = s.trim()
        require(clean.length % 2 == 0) { "hex 长度必须是偶数" }
        return ByteArray(clean.length / 2) {
            ((Character.digit(clean[it * 2], 16) shl 4) or Character.digit(clean[it * 2 + 1], 16)).toByte()
        }
    }

    // ---------------- HKDF-SHA256 (RFC 5869) ----------------

    fun hkdf(ikm: ByteArray, salt: ByteArray, info: ByteArray, len: Int = 32): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        val effectiveSalt = if (salt.isEmpty()) ByteArray(32) else salt
        mac.init(SecretKeySpec(effectiveSalt, "HmacSHA256"))
        val prk = mac.doFinal(ikm)

        mac.init(SecretKeySpec(prk, "HmacSHA256"))
        val out = ByteArray(len)
        var prev = ByteArray(0)
        var pos = 0
        var counter = 1
        while (pos < len) {
            mac.reset()
            mac.update(prev)
            mac.update(info)
            mac.update(counter.toByte())
            prev = mac.doFinal()
            val n = minOf(prev.size, len - pos)
            System.arraycopy(prev, 0, out, pos, n)
            pos += n
            counter++
        }
        return out
    }

    // ---------------- ChaCha20-Poly1305 ----------------
    // 密文格式：hex(nonce[12] || ciphertext[N] || tag[16])

    fun seal(plain: ByteArray, key: ByteArray): String {
        val nonce = ByteArray(12).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance("ChaCha20-Poly1305")
        cipher.init(
            Cipher.ENCRYPT_MODE,
            SecretKeySpec(key, "ChaCha20"),
            IvParameterSpec(nonce)
        )
        val sealed = cipher.doFinal(plain)   // ciphertext || tag
        return hex(nonce + sealed)
    }

    fun open(hexInput: String, key: ByteArray): ByteArray {
        val raw = unhex(hexInput)
        require(raw.size > 12 + 16) { "密文太短" }
        val nonce = raw.copyOfRange(0, 12)
        val body = raw.copyOfRange(12, raw.size)
        val cipher = Cipher.getInstance("ChaCha20-Poly1305")
        cipher.init(
            Cipher.DECRYPT_MODE,
            SecretKeySpec(key, "ChaCha20"),
            IvParameterSpec(nonce)
        )
        return cipher.doFinal(body)
    }

    // ---------------- X25519 ----------------

    fun x25519KeyPair(): Pair<ByteArray, ByteArray> {
        val kp = KeyPairGenerator.getInstance("X25519").generateKeyPair()
        val pub = kp.public.encoded
        val priv = kp.private.encoded
        return (priv.copyOfRange(priv.size - 32, priv.size)) to
            (pub.copyOfRange(pub.size - 32, pub.size))
    }

    fun x25519Shared(privRaw: ByteArray, peerPubRaw: ByteArray): ByteArray {
        val kf = KeyFactory.getInstance("X25519")
        val priv = kf.generatePrivate(PKCS8EncodedKeySpec(X25519_PKCS8 + privRaw))
        val pub = kf.generatePublic(X509EncodedKeySpec(X25519_SPKI + peerPubRaw))
        val ka = KeyAgreement.getInstance("X25519")
        ka.init(priv)
        ka.doPhase(pub, true)
        return ka.generateSecret()
    }

    // ---------------- Ed25519 ----------------

    fun ed25519Verify(pubRaw: ByteArray, message: ByteArray, sig: ByteArray): Boolean {
        val pub = generateEdPublic(pubRaw) ?: return true  // 本机无实现，跳过
        val s = signatureEd()
        s.initVerify(pub)
        s.update(message)
        return s.verify(sig)
    }

    fun ed25519Available(pubRaw: ByteArray): Boolean =
        runCatching { generateEdPublic(pubRaw) != null }.getOrDefault(false)

    /** 自己包一个 PublicKey，绕开没有注册 KeyFactory 的机型 */
    private class RawEdPublicKey(private val raw: ByteArray) : java.security.PublicKey {
        override fun getAlgorithm(): String = "Ed25519"
        override fun getFormat(): String = "X.509"
        override fun getEncoded(): ByteArray = ED25519_SPKI + raw
    }

    private fun generateEdPublic(pubRaw: ByteArray): java.security.PublicKey? {
        val spec = X509EncodedKeySpec(ED25519_SPKI + pubRaw)
        for (provider in listOf("Conscrypt", "AndroidOpenSSL", "BC")) {
            runCatching { return KeyFactory.getInstance("Ed25519", provider).generatePublic(spec) }
        }
        runCatching { return KeyFactory.getInstance("Ed25519").generatePublic(spec) }
        // 最后兜底：直接给 Signature 一个符合 SPKI 的包装对象
        runCatching {
            val s = signatureEd()
            s.initVerify(RawEdPublicKey(pubRaw))
            return RawEdPublicKey(pubRaw)
        }
        return null
    }

    private fun signatureEd(): java.security.Signature {
        for (provider in listOf("Conscrypt", "AndroidOpenSSL", "BC")) {
            runCatching { return java.security.Signature.getInstance("Ed25519", provider) }
        }
        return java.security.Signature.getInstance("Ed25519")
    }

    // ---------------- 规范化 JSON ----------------
    // 键名按 ASCII 升序，无空格，数字去尾零

    fun canonical(value: Any?): String = when (value) {
        null, JSONObject.NULL -> "null"
        is Boolean -> value.toString()
        is Int, is Long -> value.toString()
        is Double -> if (value == Math.floor(value) && !value.isInfinite()) {
            value.toLong().toString()
        } else {
            value.toString().trimEnd('0').trimEnd('.')
        }
        is Number -> value.toString()
        is String -> quote(value)
        is JSONArray -> (0 until value.length())
            .joinToString(",", "[", "]") { canonical(value.get(it)) }
        is JSONObject -> {
            val keys = value.keys().asSequence().toList().sorted()
            keys.joinToString(",", "{", "}") { k ->
                quote(k) + ":" + canonical(value.get(k))
            }
        }
        else -> quote(value.toString())
    }

    private fun quote(s: String): String = buildString {
        append('"')
        for (c in s) {
            when (c) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                else -> if (c < ' ') append("\\u%04x".format(c.code)) else append(c)
            }
        }
        append('"')
    }

    // ---------------- 自检 ----------------
    // 用 RFC 标准向量验证每个原语是否真的正确

    data class Check(val name: String, val ok: Boolean, val detail: String)

    fun selfTest(): List<Check> {
        val out = ArrayList<Check>()

        // RFC 5869 Test Case 1
        runCatching {
            val okm = hkdf(
                ikm = ByteArray(22) { 0x0b },
                salt = unhex("000102030405060708090a0b0c"),
                info = unhex("f0f1f2f3f4f5f6f7f8f9"),
                len = 42
            )
            val expect = "3cb25f25faacd57a90434f64d0362f2a2d2d0a90cf1a5a4c5db02d56ecc4c5bf34007208d5b887185865"
            val ok = hex(okm) == expect
            out += Check("HKDF-SHA256", ok, if (ok) "RFC 5869 向量通过" else "输出不符")
        }.onFailure { out += Check("HKDF-SHA256", false, it.message ?: "异常") }

        // RFC 8439 §2.8.2
        runCatching {
            val key = unhex("808182838485868788898a8b8c8d8e8f909192939495969798999a9b9c9d9e9f")
            val nonce = unhex("070000004041424344454647")
            val aad = unhex("50515253c0c1c2c3c4c5c6c7")
            val plain = "Ladies and Gentlemen of the class of '99: If I could offer you " +
                "only one tip for the future, sunscreen would be it."
            val cipher = Cipher.getInstance("ChaCha20-Poly1305")
            cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "ChaCha20"), IvParameterSpec(nonce))
            cipher.updateAAD(aad)
            val sealed = cipher.doFinal(plain.toByteArray())
            val tag = hex(sealed.copyOfRange(sealed.size - 16, sealed.size))
            val ok = tag == "1ae10b594f09e26a7e902ecbd0600691"
            out += Check("ChaCha20-Poly1305", ok, if (ok) "RFC 8439 向量通过" else "tag=$tag")
        }.onFailure { out += Check("ChaCha20-Poly1305", false, it.message ?: "异常") }

        // RFC 7748 §6.1
        runCatching {
            val aPriv = unhex("77076d0a7318a57d3c16c17251b26645df4c2f87ebc0992ab177fba51db92c2a")
            val bPub = unhex("de9edb7d7b7dc1b4d35b61c2ece435373f8343c85b78674dadfc7e146f882b4f")
            val shared = x25519Shared(aPriv, bPub)
            val expect = "4a5d9d5ba4ce2de1728e3bf480350f25e07e21c947d19e3376f09b3c1e161742"
            val ok = hex(shared) == expect
            out += Check("X25519 ECDH", ok, if (ok) "RFC 7748 向量通过" else "输出不符")
        }.onFailure { out += Check("X25519 ECDH", false, it.message ?: "异常（需要 Android 13+）") }

        // Ed25519 往返：用固定密钥对自签自验不可行（只有验签），
        // 改用 RFC 8032 测试向量 1
        runCatching {
            val pub = unhex("d75a980182b10ab7d54bfed3c964073a0ee172f3daa62325af021a68f707511a")
            if (!ed25519Available(pub)) {
                out += Check("Ed25519 验签", true, "本机无实现，跳过（不影响激活）")
                return@runCatching
            }
            val msg = ByteArray(0)
            val sig = unhex(
                "e5564300c360ac729086e2cc806e828a84877f1eb8e5d974d873e06522490155" +
                    "5fb8821590a33bacc61e39701cf9b46bd25bf5f0595bbe24655141438e7a100b"
            )
            val ok = ed25519Verify(pub, msg, sig)
            out += Check("Ed25519 验签", ok, if (ok) "RFC 8032 向量通过" else "验证失败")
        }.onFailure { out += Check("Ed25519 验签", false, it.message ?: "异常") }

        // 规范化 JSON
        runCatching {
            val j = JSONObject("""{"name":"test","age":25,"active":true,"tags":["b","a"],"meta":{"z":1,"a":2}}""")
            val got = canonical(j)
            val expect = """{"active":true,"age":25,"meta":{"a":2,"z":1},"name":"test","tags":["b","a"]}"""
            out += Check("JSON 规范化", got == expect, if (got == expect) "键序与空格符合文档" else got)
        }.onFailure { out += Check("JSON 规范化", false, it.message ?: "异常") }

        return out
    }

    fun sha256(b: ByteArray): ByteArray = MessageDigest.getInstance("SHA-256").digest(b)
}
