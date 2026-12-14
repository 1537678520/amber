package dev.amber.control.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class Glyph {
    Search, Close, Refresh, Warn, Check, Chevron, Bolt, Terminal, Grid, Shield, Stop, Trash, Snow, Gear, Copy, Power, Lock, Layers, Pulse, Pause, Clock
}

/**
 * 自绘图标。不用 Material Icons，保证线条粗细与 App 的细线风格一致。
 */
@Composable
fun GlyphIcon(
    kind: Glyph,
    tint: Color = Ink.Dim,
    size: Dp = 18.dp,
    stroke: Dp = 1.6.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = stroke.toPx()
        val st = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)

        fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
            drawLine(tint, Offset(w * x1, h * y1), Offset(w * x2, h * y2), sw, StrokeCap.Round)

        when (kind) {
            Glyph.Search -> {
                drawCircle(tint, w * 0.29f, Offset(w * 0.43f, h * 0.43f), style = st)
                line(0.64f, 0.64f, 0.86f, 0.86f)
            }
            Glyph.Close -> {
                line(0.28f, 0.28f, 0.72f, 0.72f)
                line(0.72f, 0.28f, 0.28f, 0.72f)
            }
            Glyph.Check -> {
                val p = Path().apply {
                    moveTo(w * 0.2f, h * 0.52f); lineTo(w * 0.4f, h * 0.72f); lineTo(w * 0.8f, h * 0.28f)
                }
                drawPath(p, tint, style = st)
            }
            Glyph.Chevron -> {
                val p = Path().apply {
                    moveTo(w * 0.38f, h * 0.24f); lineTo(w * 0.66f, h * 0.5f); lineTo(w * 0.38f, h * 0.76f)
                }
                drawPath(p, tint, style = st)
            }
            Glyph.Refresh -> {
                drawArc(
                    color = tint, startAngle = -50f, sweepAngle = 280f, useCenter = false,
                    topLeft = Offset(w * 0.2f, h * 0.2f), size = Size(w * 0.6f, h * 0.6f), style = st
                )
                val p = Path().apply {
                    moveTo(w * 0.74f, h * 0.08f); lineTo(w * 0.86f, h * 0.34f); lineTo(w * 0.58f, h * 0.34f)
                }
                drawPath(p, tint, style = st)
            }
            Glyph.Warn -> {
                val p = Path().apply {
                    moveTo(w * 0.5f, h * 0.14f); lineTo(w * 0.92f, h * 0.84f); lineTo(w * 0.08f, h * 0.84f); close()
                }
                drawPath(p, tint, style = st)
                line(0.5f, 0.40f, 0.5f, 0.60f)
                drawCircle(tint, w * 0.045f, Offset(w * 0.5f, h * 0.71f))
            }
            Glyph.Bolt -> {
                val p = Path().apply {
                    moveTo(w * 0.56f, h * 0.08f); lineTo(w * 0.28f, h * 0.55f); lineTo(w * 0.48f, h * 0.55f)
                    lineTo(w * 0.42f, h * 0.92f); lineTo(w * 0.72f, h * 0.44f); lineTo(w * 0.52f, h * 0.44f); close()
                }
                drawPath(p, tint, style = st)
            }
            Glyph.Terminal -> {
                val p = Path().apply {
                    moveTo(w * 0.16f, h * 0.32f); lineTo(w * 0.36f, h * 0.5f); lineTo(w * 0.16f, h * 0.68f)
                }
                drawPath(p, tint, style = st)
                line(0.48f, 0.7f, 0.84f, 0.7f)
            }
            Glyph.Grid -> {
                val g = w * 0.34f
                val r = CornerRadius(w * 0.08f)
                drawRoundRect(tint, Offset(w * 0.14f, h * 0.14f), Size(g, g), r, style = st)
                drawRoundRect(tint, Offset(w * 0.52f, h * 0.14f), Size(g, g), r, style = st)
                drawRoundRect(tint, Offset(w * 0.14f, h * 0.52f), Size(g, g), r, style = st)
                drawRoundRect(tint, Offset(w * 0.52f, h * 0.52f), Size(g, g), r, style = st)
            }
            Glyph.Shield -> {
                val p = Path().apply {
                    moveTo(w * 0.5f, h * 0.09f)
                    lineTo(w * 0.86f, h * 0.24f)
                    lineTo(w * 0.86f, h * 0.52f)
                    cubicTo(w * 0.86f, h * 0.72f, w * 0.68f, h * 0.86f, w * 0.5f, h * 0.93f)
                    cubicTo(w * 0.32f, h * 0.86f, w * 0.14f, h * 0.72f, w * 0.14f, h * 0.52f)
                    lineTo(w * 0.14f, h * 0.24f)
                    close()
                }
                drawPath(p, tint, style = st)
            }
            Glyph.Stop -> {
                drawRoundRect(
                    tint, Offset(w * 0.18f, h * 0.18f), Size(w * 0.64f, h * 0.64f),
                    CornerRadius(w * 0.14f), style = st
                )
            }
            Glyph.Trash -> {
                line(0.16f, 0.26f, 0.84f, 0.26f)
                line(0.40f, 0.26f, 0.40f, 0.14f)
                line(0.60f, 0.26f, 0.60f, 0.14f)
                val p = Path().apply {
                    moveTo(w * 0.24f, h * 0.26f); lineTo(w * 0.30f, h * 0.88f)
                    lineTo(w * 0.70f, h * 0.88f); lineTo(w * 0.76f, h * 0.26f)
                }
                drawPath(p, tint, style = st)
            }
            Glyph.Snow -> {
                line(0.5f, 0.08f, 0.5f, 0.92f)
                line(0.14f, 0.29f, 0.86f, 0.71f)
                line(0.14f, 0.71f, 0.86f, 0.29f)
            }
            Glyph.Gear -> {
                drawCircle(tint, w * 0.16f, Offset(w * 0.5f, h * 0.5f), style = st)
                drawCircle(tint, w * 0.34f, Offset(w * 0.5f, h * 0.5f), style = st)
                for (i in 0..7) {
                    val a = Math.toRadians((i * 45).toDouble())
                    val cx = w * 0.5f
                    val cy = h * 0.5f
                    val r1 = w * 0.34f
                    val r2 = w * 0.46f
                    drawLine(
                        tint,
                        Offset(cx + (r1 * Math.cos(a)).toFloat(), cy + (r1 * Math.sin(a)).toFloat()),
                        Offset(cx + (r2 * Math.cos(a)).toFloat(), cy + (r2 * Math.sin(a)).toFloat()),
                        sw, StrokeCap.Round
                    )
                }
            }
            Glyph.Copy -> {
                drawRoundRect(
                    tint, Offset(w * 0.32f, h * 0.32f), Size(w * 0.5f, h * 0.5f),
                    CornerRadius(w * 0.1f), style = st
                )
                val p = Path().apply {
                    moveTo(w * 0.18f, h * 0.62f); lineTo(w * 0.18f, h * 0.18f); lineTo(w * 0.62f, h * 0.18f)
                }
                drawPath(p, tint, style = st)
            }
            Glyph.Pause -> {
                drawRoundRect(tint, Offset(w * 0.26f, h * 0.18f),
                    Size(w * 0.16f, h * 0.64f), CornerRadius(w * 0.06f), style = st)
                drawRoundRect(tint, Offset(w * 0.58f, h * 0.18f),
                    Size(w * 0.16f, h * 0.64f), CornerRadius(w * 0.06f), style = st)
            }
            Glyph.Clock -> {
                drawCircle(tint, w * 0.36f, Offset(w * 0.5f, h * 0.5f), style = st)
                line(0.5f, 0.3f, 0.5f, 0.52f)
                line(0.5f, 0.52f, 0.68f, 0.62f)
            }
            Glyph.Pulse -> {
                val p = Path().apply {
                    moveTo(w * 0.08f, h * 0.5f)
                    lineTo(w * 0.32f, h * 0.5f)
                    lineTo(w * 0.44f, h * 0.22f)
                    lineTo(w * 0.58f, h * 0.78f)
                    lineTo(w * 0.7f, h * 0.5f)
                    lineTo(w * 0.92f, h * 0.5f)
                }
                drawPath(p, tint, style = st)
            }
            Glyph.Layers -> {
                line(0.22f, 0.26f, 0.78f, 0.26f)
                line(0.22f, 0.5f, 0.78f, 0.5f)
                line(0.22f, 0.74f, 0.6f, 0.74f)
            }
            Glyph.Lock -> {
                val p = Path().apply {
                    moveTo(w * 0.3f, h * 0.46f)
                    lineTo(w * 0.3f, h * 0.34f)
                    cubicTo(w * 0.3f, h * 0.14f, w * 0.7f, h * 0.14f, w * 0.7f, h * 0.34f)
                    lineTo(w * 0.7f, h * 0.46f)
                }
                drawPath(p, tint, style = st)
                drawRoundRect(
                    tint, Offset(w * 0.2f, h * 0.46f), Size(w * 0.6f, h * 0.4f),
                    CornerRadius(w * 0.1f), style = st
                )
            }
            Glyph.Power -> {
                drawArc(
                    tint, -60f, 300f, false,
                    Offset(w * 0.18f, h * 0.2f), Size(w * 0.64f, h * 0.64f), style = st
                )
                line(0.5f, 0.1f, 0.5f, 0.44f)
            }
        }
    }
}

@Composable
fun Hairline(modifier: Modifier = Modifier, color: Color = Ink.Line) {
    Box(modifier.fillMaxWidth().height(1.dp).background(color))
}

@Composable
fun Panel(
    modifier: Modifier = Modifier,
    padding: Dp = 16.dp,
    color: Color = Ink.Surface,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(color)
            .border(1.dp, Ink.Line, RoundedCornerShape(18.dp))
            .padding(padding),
        content = content,
    )
}

@Composable
fun Caps(text: String, color: Color = Ink.Dim, size: Int = 10) {
    Text(
        text = text,
        color = color,
        fontSize = size.sp,
        letterSpacing = 1.8.sp,
        fontWeight = FontWeight.Medium,
    )
}

@Composable
fun Pill(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    dot: Boolean = false,
    bg: Color = Color.Transparent,
) {
    Row(
        modifier
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, color.copy(alpha = 0.35f), CircleShape)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (dot) {
            Box(Modifier.size(5.dp).clip(CircleShape).background(color))
            Spacer(Modifier.width(6.dp))
        }
        Text(text, color = color, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun ActionRow(
    glyph: Glyph,
    title: String,
    desc: String? = null,
    tint: Color = Ink.Text,
    danger: Boolean = false,
    trailing: @Composable (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlyphIcon(glyph, tint = if (danger) Ink.Red else Ink.Dim, size = 17.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                color = if (danger) Ink.Red else tint,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (desc != null) {
                Spacer(Modifier.height(2.dp))
                Text(desc, color = Ink.Dim2, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (trailing != null) trailing() else GlyphIcon(Glyph.Chevron, tint = Ink.Dim2, size = 14.dp)
    }
}

@Composable
fun PrimaryButton(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Ink.Amber,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Row(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (enabled) color else Ink.Surface2)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text,
            color = if (enabled) Color(0xFF100C04) else Ink.Dim2,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.4.sp,
        )
    }
}

@Composable
fun StatColumn(value: String, label: String, modifier: Modifier = Modifier, accent: Color = Ink.Text) {
    Column(modifier) {
        Text(
            value,
            color = accent,
            fontSize = 26.sp,
            fontWeight = FontWeight.Light,
            letterSpacing = (-0.5).sp,
        )
        Spacer(Modifier.height(4.dp))
        Caps(label)
    }
}
