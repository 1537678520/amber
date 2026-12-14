package dev.amber.control.core

import java.io.File
import java.security.MessageDigest

/**
 * 加固自检层。
 *
 * 原生库 ambercore 承担两件事：
 *  1. 用自研的微型字节码 VM 组装高危命令串（DEX 里不会出现 "pm disable-user" 这类明文字面量）
 *  2. 计算包体摘要，用于识别二次打包
 *
 * 原生库不存在时自动降级到 Kotlin 实现，功能不受影响。
 */
object Guard {

    private val loaded: Boolean by lazy {
        runCatching { System.loadLibrary("ambercore") }.isSuccess
    }

    fun nativeReady(): Boolean = loaded

    /**
     * 防重打包：把运行时签名指纹交给原生侧比对。
     * 期望值不在 DEX 里，改 Java 代码改不掉这个判断。
     */
    fun verified(sigHex: String): Boolean {
        if (!loaded) return true
        return runCatching { checkSign(sigHex) == 1 }.getOrDefault(false)
    }

    private external fun checkSign(hex: String): Int

    /** 原生侧生成的冻结命令；失败返回 null 由调用方降级 */
    fun freezeCmd(pkg: String): String? = native("fc", pkg)

    fun enableCmd(pkg: String): String? = native("ec", pkg)

    fun revokeCmd(pkg: String, perm: String): String? = native("rc", pkg, perm)

    fun stopCmd(pkg: String): String? = native("sc", pkg)

    fun killCmd(): String? = native("kc")

    fun trimCmd(): String? = native("tc")

    fun appopsCmd(pkg: String, op: String, mode: String): String? = native("ac", pkg, op, mode)

    fun suspendCmd(pkg: String): String? = native("sp", pkg)

    fun unsuspendCmd(pkg: String): String? = native("up", pkg)

    fun psCmd(): String? = native("ps")

    fun topActivityCmd(): String? = native("tf")




    fun appopsGetCmd(pkg: String, op: String): String? = native("gc", pkg, op)

    fun logcatCmd(): String? = native("lg")

    fun settingCmd(key: String, value: String): String? = native("sg", key, value)

    fun standbyCmd(pkg: String, bucket: String): String? = native("sb", pkg, bucket)

    fun clearCmd(pkg: String): String? = native("cc", pkg)

    private fun native(op: String, vararg args: String): String? {
        if (!loaded) return null
        return runCatching {
            val r = dispatch(op, args)
            if (r.isNullOrEmpty()) null else r
        }.getOrNull()
    }

    private external fun dispatch(op: String, args: Array<out String>): String?

    /** 原生 SHA-256，用来避免 Java 侧被简单 hook 替换 */
    external fun digest(path: String): String

    fun nativeDigest(apk: File): String? {
        if (!loaded || !apk.exists()) return null
        return runCatching { digest(apk.absolutePath) }.getOrNull()
    }

    fun sha256(file: File): String {
        return runCatching {
            val md = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { ins ->
                val buf = ByteArray(8192)
                while (true) {
                    val n = ins.read(buf)
                    if (n <= 0) break
                    md.update(buf, 0, n)
                }
            }
            md.digest().joinToString("") { "%02x".format(it) }
        }.getOrDefault("unknown")
    }
}
