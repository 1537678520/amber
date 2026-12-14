package dev.amber.control.i18n

import android.content.Context
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import java.util.Locale

/**
 * 中英切换。
 *
 * 三种模式：跟随系统 / 强制中文 / 强制英文。
 * 选择存在 SharedPreferences，重启后仍然生效。
 *
 * 之所以用 MutableState 而不是每次读磁盘：切换语言要立刻让整个界面重组，
 * Compose 观察到这个状态变化就会重绘所有用到 L() 的地方。
 */
object Locale_ {

    const val MODE_SYSTEM = 0
    const val MODE_ZH = 1
    const val MODE_EN = 2

    private const val PREF = "amber_locale"
    private const val KEY = "mode"

    /** 当前模式，0=系统 1=中文 2=英文 */
    val mode: MutableState<Int> = mutableStateOf(MODE_SYSTEM)

    fun load(ctx: Context) {
        mode.value = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .getInt(KEY, MODE_SYSTEM)
    }

    fun set(ctx: Context, m: Int) {
        mode.value = m
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putInt(KEY, m).apply()
    }

    /** 当前是否使用中文 */
    fun chinese(): Boolean = when (mode.value) {
        MODE_ZH -> true
        MODE_EN -> false
        else -> Locale.getDefault().language.startsWith("zh")
    }
}

/**
 * 双语取词。
 *
 * 注意：这里读取 Locale_.mode（Compose State），
 * 在 Composable 里调用会建立订阅关系，切换语言时界面自动刷新。
 */
fun L(zh: String, en: String): String =
    if (Locale_.chinese()) zh else en
