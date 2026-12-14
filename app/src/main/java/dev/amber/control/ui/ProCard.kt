package dev.amber.control.ui

import dev.amber.control.i18n.L
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.amber.control.MainViewModel

private val PRO_FEATURES = listOf(
    Triple("批量冻结", "多选后一次处理几十个应用，自动跳过系统关键组件", Glyph.Stop),
    Triple("隐私开关", "剪贴板、后台弹出、应用列表、后台运行，四项一键盘点", Glyph.Shield),
    Triple("待机分组", "把重要应用设为活跃、流氓软件设为受限，比系统电池优化管用", Glyph.Bolt),
    Triple("调校工具", "动画缩放 0.5x~1.5x，应用内直接抓日志", Glyph.Gear),
)

/**
 * 折叠式 Pro 卡片。
 * 免费版显示"升级到 Pro"，Pro 版显示"你正在使用 Pro"并列出多出来的功能。
 * 只在点击后展开，避免一屏文字。
 */
@Composable
fun ProCard(vm: MainViewModel) {
    val isPro = vm.proUnlocked
    var open by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Ink.Surface)
            .border(
                1.dp,
                if (isPro) Ink.Amber.copy(alpha = 0.25f) else Ink.Line,
                RoundedCornerShape(18.dp),
            )
            .clickable { open = !open }
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Ink.AmberSoft),
                contentAlignment = Alignment.Center,
            ) {
                GlyphIcon(Glyph.Bolt, tint = Ink.Amber, size = 15.dp)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (isPro) "琥珀 Pro" else "升级到 Pro",
                    color = Ink.Text,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    if (isPro) "已解锁 ${PRO_FEATURES.size} 项增强功能"
                    else "批量冻结 · 隐私开关 · 调校工具",
                    color = Ink.Dim2,
                    fontSize = 10.5.sp,
                )
            }
            GlyphIcon(
                Glyph.Chevron,
                tint = Ink.Dim2,
                size = 13.dp,
                modifier = Modifier.rotate(if (open) 90f else 0f),
            )
        }

        AnimatedVisibility(
            visible = open,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            Column {
                Spacer(Modifier.height(14.dp))
                Hairline()
                Spacer(Modifier.height(14.dp))

                PRO_FEATURES.forEach { (title, desc, glyph) ->
                    Row(
                        Modifier.padding(bottom = 14.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Box(
                            Modifier
                                .padding(top = 2.dp)
                                .size(22.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(Ink.AmberSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            GlyphIcon(glyph, tint = Ink.Amber, size = 11.dp)
                        }
                        Spacer(Modifier.width(11.dp))
                        Column {
                            Text(
                                title,
                                color = Ink.Text,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                desc,
                                color = Ink.Dim,
                                fontSize = 10.5.sp,
                                lineHeight = 15.sp,
                            )
                        }
                    }
                }

                if (!isPro) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Ink.Amber)
                            .clickable { openPro(vm) }
                            .padding(vertical = 11.dp),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            "获取 Pro",
                            color = androidx.compose.ui.graphics.Color(0xFF100C04),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(5.dp)
                                .clip(androidx.compose.foundation.shape.CircleShape)
                                .background(Ink.Green),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "授权有效 · 免费版功能一样不少",
                            color = Ink.Dim2,
                            fontSize = 10.5.sp,
                        )
                    }
                }
            }
        }
    }
}

private fun openPro(vm: MainViewModel) {
    vm.showActivation = true
}
