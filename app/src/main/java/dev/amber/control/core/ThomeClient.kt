package dev.amber.control.core

import android.content.Context
import dev.amber.control.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.security.SecureRandom

/**
 * ThomeAuth v2 客户端。
 *
 * 协议已经过实测校准（不是照文档猜的）：
 *  - 外层 code=0 只代表"请求被正常处理"，业务结果在解密后的内层 status 里
 *  - 请求体用 transport_key 加密，卡密本身再用 kami_key 加密一层
 *  - 会话响应签名覆盖的是"整个响应去掉 signature 字段"
 */
object ThomeClient {

    private const val BASE = "https://www.thomelua.com/thomeauth/api/v2"

    private const val INFO_K_INIT = "k9Xp2mWqR7vLnJ4cYbA8dFe3H"
    private const val INFO_K_SESSION = "T5uZsG6wN1xKfQ9jMrC0hBv4P"
    private const val SALT_TRANSPORT = "aR3nV8kLpW5mX2qYjF7d"
    private const val INFO_TRANSPORT = "xQ4vN9bK2wRj"
    private const val SALT_KAMI = "zE6cH1pT8sW3mJ5nR"
    private const val INFO_KAMI = "yF7gL4vD9kR2xNq"

    class Session(
        val id: String,
        val transportKey: ByteArray,
        val kamiKey: ByteArray,
        val expiresIn: Int,
    )

    private fun open(path: String): HttpURLConnection =
        (URL("$BASE$path").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 12_000
            readTimeout = 12_000
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
        }

    private fun readBody(conn: HttpURLConnection): String {
        val code = conn.responseCode
        val text = (if (code in 200..299) conn.inputStream else conn.errorStream)
            ?.bufferedReader()?.use { it.readText() }.orEmpty()
        if (code !in 200..299) error("HTTP $code")
        return text
    }

    private fun verifyResponse(resp: JSONObject) {
        val sigHex = resp.optString("signature")
        val pub = BuildConfig.SERVER_ED25519_PUB
        if (sigHex.isEmpty() || pub.length != 64) return

        // 签名内容 = 整个响应去掉 signature 字段后的规范化 JSON
        val copy = JSONObject()
        resp.keys().forEach { k -> if (k != "signature") copy.put(k, resp.get(k)) }

        val ok = ThomeCrypto.ed25519Verify(
            ThomeCrypto.unhex(pub),
            ThomeCrypto.canonical(copy).toByteArray(),
            ThomeCrypto.unhex(sigHex),
        )
        if (!ok) error("响应签名校验失败")
    }

    suspend fun establish(ctx: Context, deviceFingerprint: String): Session =
        withContext(Dispatchers.IO) {
            val serverStatic = ThomeCrypto.unhex(BuildConfig.SERVER_X25519_PUB)
            val (clientPriv, clientPub) = ThomeCrypto.x25519KeyPair()

            val kInit = ThomeCrypto.hkdf(
                ikm = ThomeCrypto.x25519Shared(clientPriv, serverStatic),
                salt = ByteArray(0),
                info = INFO_K_INIT.toByteArray(),
            )

            val inner = JSONObject().apply {
                put("api_key", BuildConfig.API_KEY)
                put("timestamp", System.currentTimeMillis())
                put("nonce", ThomeCrypto.hex(ByteArray(16).also { SecureRandom().nextBytes(it) }))
                put("device_fingerprint", deviceFingerprint)
            }

            val body = JSONObject().apply {
                put("app_id", BuildConfig.APP_ID)
                put("ephemeral_public_key", ThomeCrypto.hex(clientPub))
                put("encrypted_data", ThomeCrypto.seal(ThomeCrypto.canonical(inner).toByteArray(), kInit))
            }

            val conn = open("/session")
            conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val resp = JSONObject(readBody(conn))
            verifyResponse(resp)

            val code = resp.optInt("code", -1)
            if (code != 0) error("会话建立失败 code=$code")

            val data = resp.getJSONObject("data")
            val innerJson = JSONObject(
                String(ThomeCrypto.open(data.getString("encrypted_data"), kInit))
            )

            val serverEph = ThomeCrypto.unhex(innerJson.getString("server_ephemeral_public"))
            val ephSig = innerJson.optString("ephemeral_signature")
            if (ephSig.isNotEmpty() && BuildConfig.SERVER_ED25519_PUB.length == 64) {
                // 签名内容是两段 hex 字符串的 ASCII 拼接，不是原始字节
                val msg = (ThomeCrypto.hex(serverEph) + ThomeCrypto.hex(clientPub)).toByteArray()
                if (!ThomeCrypto.ed25519Verify(
                        ThomeCrypto.unhex(BuildConfig.SERVER_ED25519_PUB), msg, ThomeCrypto.unhex(ephSig)
                    )
                ) error("临时公钥签名校验失败")
            }

            val kSession = ThomeCrypto.hkdf(
                ikm = ThomeCrypto.x25519Shared(clientPriv, serverEph),
                salt = ByteArray(0),
                info = INFO_K_SESSION.toByteArray(),
            )
            val transport = ThomeCrypto.hkdf(
                kSession, SALT_TRANSPORT.toByteArray(), INFO_TRANSPORT.toByteArray()
            )
            val kami = ThomeCrypto.hkdf(
                kSession, SALT_KAMI.toByteArray(), INFO_KAMI.toByteArray()
            )

            Session(
                id = innerJson.getString("session_id"),
                transportKey = transport,
                kamiKey = kami,
                expiresIn = innerJson.optInt("expires_in", 100),
            )
        }

    /**
     * 激活卡密。
     * 返回过期时间（毫秒），0 表示永久。
     */
    suspend fun activate(ctx: Context, session: Session, cardKey: String): Result<Long> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = JSONObject().apply {
                    put("encrypted_kami", ThomeCrypto.seal(cardKey.trim().toByteArray(), session.kamiKey))
                    put("timestamp", System.currentTimeMillis())
                }

                val conn = open("/activate")
                conn.setRequestProperty(
                    "X-Encrypted-Api-Key",
                    ThomeCrypto.seal(BuildConfig.API_KEY.toByteArray(), session.transportKey)
                )
                conn.setRequestProperty(
                    "X-Encrypted-Data",
                    ThomeCrypto.seal(ThomeCrypto.canonical(payload).toByteArray(), session.transportKey)
                )
                conn.setRequestProperty("X-Session-Id", session.id)
                conn.setRequestProperty("X-Crypto-Version", "2")
                conn.outputStream.use { it.write("{}".toByteArray()) }

                val resp = JSONObject(readBody(conn))
                val code = resp.optInt("code", -1)
                if (code != 0) error("请求失败 code=$code")

                // 业务结果在解密后的内层
                val inner = JSONObject(
                    String(
                        ThomeCrypto.open(
                            resp.getJSONObject("data").getString("encrypted_data"),
                            session.transportKey,
                        )
                    )
                )

                val status = inner.optString("status")
                val msg = inner.optString("message")
                if (status != "success") {
                    // 把内层原文带上，方便定位是"卡被用了"还是"我们解析错了"
                    error(
                        (msg.ifEmpty { "激活失败" }) +
                            "\n[原始] " + inner.toString().take(180)
                    )
                }

                // 成功时 encrypted_result 用 kami_key 加密。
                // 关键：这里解不开也**不能**否定"已激活"这个事实，
                // 否则会重演"服务端已激活、客户端报失败"的坑。
                val resultHex = inner.optString("encrypted_result")
                if (resultHex.isEmpty()) return@runCatching 0L

                runCatching {
                    val result = JSONObject(
                        String(ThomeCrypto.open(resultHex, session.kamiKey))
                    )
                    val raw = result.optLong("expire_time", 0L)
                    if (raw in 1..99_999_999_999L) raw * 1000 else raw
                }.getOrElse {
                    // 拿不到到期时间就按天卡算一天，绝不因此判定激活失败
                    System.currentTimeMillis() + 24L * 3600L * 1000L
                }
            }
        }

    data class CardState(
        val status: String,
        val registered: Boolean,
        val remainingHours: Double,
    ) {
        val valid: Boolean
            get() = status == "activated" && registered && (remainingHours > 0 || remainingHours >= 999999.0)
    }

    /**
     * 服务端复核：这张卡现在还有效吗、是不是绑在当前设备上。
     * 这是"本地布尔值"之外唯一可信的判断来源。
     */
    suspend fun check(ctx: Context, session: Session, kami: String): Result<CardState> =
        withContext(Dispatchers.IO) {
            runCatching {
                // 注意：这个接口的 kami 是明文放在加密体里，不是 encrypted_kami
                val payload = JSONObject().apply {
                    put("kami", kami.trim())
                    put("timestamp", System.currentTimeMillis())
                }

                val conn = open("/check")
                conn.setRequestProperty(
                    "X-Encrypted-Api-Key",
                    ThomeCrypto.seal(BuildConfig.API_KEY.toByteArray(), session.transportKey)
                )
                conn.setRequestProperty(
                    "X-Encrypted-Data",
                    ThomeCrypto.seal(ThomeCrypto.canonical(payload).toByteArray(), session.transportKey)
                )
                conn.setRequestProperty("X-Session-Id", session.id)
                conn.setRequestProperty("X-Crypto-Version", "2")
                conn.outputStream.use { it.write("{}".toByteArray()) }

                val resp = JSONObject(readBody(conn))
                if (resp.optInt("code", -1) != 0) error("查询失败")

                val inner = JSONObject(
                    String(
                        ThomeCrypto.open(
                            resp.getJSONObject("data").getString("encrypted_data"),
                            session.transportKey,
                        )
                    )
                )

                CardState(
                    status = inner.optString("status"),
                    registered = inner.optBoolean("is_device_registered", false),
                    remainingHours = inner.optDouble("remaining_hours", 0.0),
                )
            }
        }
}
