package dev.amber.control.ui

import dev.amber.control.i18n.L
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.amber.control.MainViewModel

/** Pro 专属：动画缩放 + 日志抓取 */
@Composable
fun ToolsScreen(vm: MainViewModel) {
    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(20.dp, 4.dp, 20.dp, 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Panel(padding = 18.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Caps("动画缩放")
                    Spacer(Modifier.weight(1f))
                    Pill("PRO", Ink.Amber, bg = Ink.AmberSoft)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "把系统动画调快，手感立刻变利落。改的是 settings global。",
                    color = Ink.Dim,
                    fontSize = 11.5.sp,
                    lineHeight = 17.sp,
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("0.5", "1.0", "1.5").forEach { v ->
                        Box(
                            Modifier
                                .clip(CircleShape)
                                .background(Ink.AmberSoft)
                                .border(1.dp, Ink.Amber.copy(alpha = 0.4f), CircleShape)
                                .clickable { vm.setAnimScale(v) }
                                .padding(horizontal = 18.dp, vertical = 8.dp),
                        ) {
                            Text(
                                "${v}x",
                                color = Ink.Amber,
                                fontSize = 12.5.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }
        }

        item {
            Panel(padding = 18.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Caps("日志抓取")
                    Spacer(Modifier.weight(1f))
                    Text(
                        if (vm.logLoading) "抓取中…" else "抓取",
                        color = Ink.Amber,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(Ink.AmberSoft)
                            .clickable(enabled = !vm.logLoading) { vm.grabLogcat() }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "最近 300 行，不用连电脑。崩溃时先抓一份再反馈。",
                    color = Ink.Dim,
                    fontSize = 11.5.sp,
                    lineHeight = 17.sp,
                )

                val text = vm.logText
                if (text != null) {
                    Spacer(Modifier.height(12.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(max = 340.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Ink.Bg)
                            .border(1.dp, Ink.Line, RoundedCornerShape(10.dp))
                            .padding(10.dp),
                    ) {
                        Column(Modifier.verticalScroll(rememberScrollState())) {
                            Text(
                                text,
                                color = Ink.Dim,
                                fontSize = 9.5.sp,
                                fontFamily = FontFamily.Monospace,
                                lineHeight = 14.sp,
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "复制全部",
                        color = Ink.Amber,
                        fontSize = 11.5.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { vm.copy(text) }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }
        }

        item {
            Panel(padding = 18.dp) {
                Caps("其他")
                Spacer(Modifier.height(10.dp))
                Text(
                    "待机分组在「应用」详情里调整；批量冻结在「应用」页右上角。",
                    color = Ink.Dim2,
                    fontSize = 11.sp,
                    lineHeight = 17.sp,
                )
            }
        }
    }
}
