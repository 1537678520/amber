package dev.amber.control.i18n

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import java.util.Locale

/**
 * 中英双语取词。
 *
 * 没走 values-en/ 资源体系：界面里大量文案是运行时拼接的
 * （"已冻结 $label"、"失败（${code}）"），资源文件处理不了这种组合，
 * 用函数表更直接，也方便逐条校对。
 *
 * 语言跟随系统：以 zh 开头用中文，否则英文。
 */
fun isChinese(tag: String = Locale.getDefault().language): Boolean = tag.startsWith("zh")

/** 非 Composable 场景（ViewModel、错误信息、枚举标签） */
fun L(zh: String, en: String): String = if (isChinese()) zh else en

/** Composable 里也直接用 L()——读的是同一个系统 Locale */
@Composable
fun rememberLang(): Boolean = isChinese(LocalConfiguration.current.locales[0]?.language ?: "zh")
