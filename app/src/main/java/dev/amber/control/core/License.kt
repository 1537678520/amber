package dev.amber.control.core

import android.content.Context
import android.provider.Settings
import java.security.MessageDigest

/**
 * 授权状态的本地存储。
 *
 * 说明：这里只做"记住结果"，真正的判定在服务端。
 * 本地缓存是为了断网时也能用，代价是拿到 root 的人可以伪造——所以别把安全全押在这。
 */
object License {

    private const val PREF = "amber_license"

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)

    /**
     * 设备码：Android ID + 签名指纹派生。
     * 换设备、换签名都会变，用来做单设备绑定。
     */
    fun deviceCode(ctx: Context, signature: String): String {
        val id = runCatching {
            Settings.Secure.getString(ctx.contentResolver, Settings.Secure.ANDROID_ID) ?: ""
        }.getOrDefault("")
        val raw = "$id|$signature|amber-pro"
        val md = MessageDigest.getInstance("SHA-256")
        val hex = md.digest(raw.toByteArray()).joinToString("") { "%02x".format(it) }
        return hex.take(16).uppercase().chunked(4).joinToString("-")
    }

    fun savedKey(ctx: Context): String = prefs(ctx).getString("key", "") ?: ""

    fun expiresAt(ctx: Context): Long = prefs(ctx).getLong("exp", 0L)

    fun isActive(ctx: Context): Boolean {
        if (savedKey(ctx).isEmpty()) return false
        val exp = expiresAt(ctx)
        return exp == 0L || exp > System.currentTimeMillis()
    }

    fun save(ctx: Context, key: String, expiresAt: Long) {
        prefs(ctx).edit().putString("key", key).putLong("exp", expiresAt).apply()
    }

    fun clear(ctx: Context) {
        prefs(ctx).edit().clear().apply()
    }
}
