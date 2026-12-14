package dev.amber.control.core

import android.content.Context

/**
 * 延时冻结的待执行队列。
 * 用 WorkManager 太重，这里用 AlarmManager + 一个 BroadcastReceiver，
 * 不依赖前台驻留，应用被杀掉也会按时触发。
 */
object NextRun {

    private const val PREF = "amber_next_run"

    const val MODE_FREEZE = 1
    const val MODE_SUSPEND = 2

    fun putSuspend(ctx: Context, pkg: String, atMillis: Long) {
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .edit()
            .putLong("t:$pkg", atMillis)
            .putInt("m:$pkg", MODE_SUSPEND)
            .apply()
    }

    fun modeOf(ctx: Context, pkg: String): Int =
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getInt("m:$pkg", MODE_FREEZE)

    fun put(ctx: Context, pkg: String, atMillis: Long, freeze: Boolean) {
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .edit()
            .putLong("t:$pkg", atMillis)
            .putInt("m:$pkg", if (freeze) MODE_FREEZE else MODE_FREEZE)
            .apply()
    }

    fun all(ctx: Context): List<Triple<String, Long, Boolean>> {
        val p = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        return p.all.keys
            .filter { it.startsWith("t:") }
            .mapNotNull { k ->
                val pkg = k.removePrefix("t:")
                val t = p.getLong(k, 0L)
                if (t <= 0L) null else Triple(pkg, t, p.getBoolean("f:$pkg", true))
            }
            .sortedBy { it.second }
    }

    fun remove(ctx: Context, pkg: String) {
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .edit().remove("t:$pkg").remove("f:$pkg").remove("m:$pkg").apply()
    }
}
