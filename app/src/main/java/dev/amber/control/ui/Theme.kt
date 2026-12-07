package dev.amber.control.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** 琥珀的色板：近黑底 + 一点琥珀，其余全部是灰阶。 */
object Ink {
    val Bg = Color(0xFF08080A)
    val Surface = Color(0xFF0E0E12)
    val Surface2 = Color(0xFF15151B)
    val Line = Color(0xFF232329)
    val Line2 = Color(0xFF2E2E36)
    val Text = Color(0xFFF3F3F5)
    val Dim = Color(0xFF85858F)
    val Dim2 = Color(0xFF5A5A64)
    val Amber = Color(0xFFF2A93B)
    val AmberSoft = Color(0x1AF2A93B)
    val Green = Color(0xFF4ADE80)
    val GreenSoft = Color(0x1A4ADE80)
    val Red = Color(0xFFF2555A)
    val RedSoft = Color(0x1AF2555A)
}

val Mono = FontFamily.Monospace

@Composable
fun AmberTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Ink.Amber,
            onPrimary = Color.Black,
            background = Ink.Bg,
            onBackground = Ink.Text,
            surface = Ink.Surface,
            onSurface = Ink.Text,
            surfaceVariant = Ink.Surface2,
            onSurfaceVariant = Ink.Dim,
            outline = Ink.Line,
            error = Ink.Red,
        ),
        typography = Typography(
            bodyLarge = TextStyle(fontSize = 15.sp, color = Ink.Text),
            bodyMedium = TextStyle(fontSize = 13.sp, color = Ink.Text),
            labelSmall = TextStyle(fontSize = 10.sp, color = Ink.Dim, letterSpacing = 1.2.sp),
        ),
        content = content,
    )
}

/** 小字标签：全大写感、宽字距 */
@Composable
fun labelStyle(size: Int = 10) = TextStyle(
    fontSize = size.sp,
    color = Ink.Dim,
    letterSpacing = 1.6.sp,
    fontWeight = FontWeight.Medium,
)
