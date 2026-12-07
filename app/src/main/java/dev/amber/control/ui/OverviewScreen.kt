package dev.amber.control.ui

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.amber.control.AppFilter
import dev.amber.control.MainViewModel
import dev.amber.control.Tab
import dev.amber.control.core.OpLog

@Composable
fun OverviewScreen(vm: MainViewModel) {
    val logs by OpLog.list.collectAsState()

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp, 4.dp, 20.dp, 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { LinkPanel(vm) }
        item { StatsPanel(vm) }
        item {
            Spacer(Modifier.height(2.dp))
            Caps("快捷操作")
        }
        item { QuickGrid(vm) }
        item { ProCard(vm) }
        item {
            Spacer(Modifier.height(2.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Caps("最近操作")
                Spacer(Modifier.weight(1f))
                Text(
                    "全部",
                    color = Ink.Dim,
                    fontSize = 11.sp,
                    modifier = Modifier.clickable { vm.tab = Tab.Logs },
                )
            }
        }
        if (logs.isEmpty()) {
            item {
                Panel {
                    Text("还没有执行过命令。", color = Ink.Dim, fontSize = 13.sp)
                    Spacer(Modifier.height(4.dp))
                    Text("冻结、清理、撤销权限都会在这里留痕。", color = Ink.Dim2, fontSize = 11.sp)
                }
            }
        } else {
            items(minOf(logs.size, 3)) { i ->
                val e = logs[i]
                Panel(padding = 12.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "$ " + e.cmd,
                            color = Ink.Amber,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (e.ok) "0" else "${e.code}",
                            color = if (e.ok) Ink.Green else Ink.Red,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                        )
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(4.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Ink.Surface)
                    .border(1.dp, Ink.Line, RoundedCornerShape(16.dp))
                    .clickable { vm.showGuide = true }
                    .padding(horizontal = 16.dp, vertical = 15.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlyphIcon(Glyph.Terminal, tint = Ink.Dim, size = 16.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("使用说明", color = Ink.Text, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(3.dp))
                    Text(
                        "原理、每个按钮做什么、出问题怎么查",
                        color = Ink.Dim2,
                        fontSize = 10.5.sp,
                    )
                }
                GlyphIcon(Glyph.Chevron, tint = Ink.Dim2, size = 14.dp)
            }
        }
    }
}

@Composable
private fun LinkPanel(vm: MainViewModel) {
    val connected = vm.ready && vm.granted
    Panel(padding = 18.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Caps("Shizuku 特权通道")
            Spacer(Modifier.weight(1f))
            Pill(
                text = if (connected) "已连接" else if (vm.ready) "待授权" else "未运行",
                color = when {
                    connected -> Ink.Green
                    vm.ready -> Ink.Amber
                    else -> Ink.Red
                },
                dot = true,
                bg = when {
                    connected -> Ink.GreenSoft
                    vm.ready -> Ink.AmberSoft
                    else -> Ink.RedSoft
                },
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            if (connected) "shell · uid ${vm.uid}" else "—",
            color = Ink.Text,
            fontSize = 22.sp,
            fontWeight = FontWeight.Light,
            fontFamily = FontFamily.Monospace,
            letterSpacing = (-0.4).sp,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            when {
                connected -> "Shizuku API ${vm.version} · 命令经 ADB 身份执行，不写入系统分区"
                vm.ready -> "已检测到 Shizuku 服务，需要你手动授予琥珀权限"
                else -> "需要先安装并启动 Shizuku，或在开发者选项里通过 ADB 启动服务"
            },
            color = Ink.Dim,
            fontSize = 11.5.sp,
            lineHeight = 17.sp,
        )
        if (!connected) {
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                PrimaryButton(
                    text = if (vm.ready) "请求授权" else "打开 Shizuku",
                    onClick = {
                        if (vm.ready) vm.requestShizuku() else openShizuku(vm)
                    },
                )
                Spacer(Modifier.width(14.dp))
                Text(
                    "下载 Shizuku →",
                    color = Ink.Amber,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .clickable { openShizukuDownload() }
                        .padding(vertical = 6.dp),
                )
            }
        } else {
            Spacer(Modifier.height(12.dp))
            Text(
                "下载 Shizuku →",
                color = Ink.Dim2,
                fontSize = 11.sp,
                modifier = Modifier
                    .clickable { openShizukuDownload() }
                    .padding(vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun StatsPanel(vm: MainViewModel) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        MiniStat("已冻结", vm.frozenCount.toString(), Ink.Amber, Modifier.weight(1f)) {
            vm.go(Tab.Apps, AppFilter.Frozen)
        }
        MiniStat("系统应用", vm.systemCount.toString(), Ink.Text, Modifier.weight(1f)) {
            vm.go(Tab.Apps, AppFilter.System)
        }
        MiniStat("危险授权", vm.dangerCount.toString(), Ink.Text, Modifier.weight(1f)) {
            vm.go(Tab.Perms)
            vm.scanPerms()
        }
    }
}

@Composable
private fun MiniStat(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Ink.Surface)
            .border(1.dp, Ink.Line, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
    ) {
        Text(
            value,
            color = accent,
            fontSize = 24.sp,
            fontWeight = FontWeight.Light,
            letterSpacing = (-0.4).sp,
        )
        Spacer(Modifier.height(6.dp))
        Text(label, color = Ink.Dim, fontSize = 10.5.sp, letterSpacing = 0.6.sp)
    }
}

@Composable
private fun QuickGrid(vm: MainViewModel) {
    val busyAll = vm.busy == "__all__"
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QuickTile("清理后台", "回收全部后台进程", Glyph.Bolt, Modifier.weight(1f), busyAll) { vm.killAll() }
            QuickTile("丢弃缓存", "清空各应用缓存区", Glyph.Snow, Modifier.weight(1f), busyAll) { vm.trimCaches() }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QuickTile("冻结管理", "${vm.frozenCount} 个已封存", Glyph.Stop, Modifier.weight(1f), false) {
                vm.go(Tab.Apps, AppFilter.Frozen)
            }
            QuickTile("权限审计", "审计危险授权", Glyph.Shield, Modifier.weight(1f), false) {
                vm.go(Tab.Perms); vm.scanPerms()
            }
        }
    }
}

@Composable
private fun QuickTile(
    title: String,
    sub: String,
    glyph: Glyph,
    modifier: Modifier = Modifier,
    busy: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Ink.Surface)
            .border(1.dp, Ink.Line, RoundedCornerShape(16.dp))
            .clickable(enabled = !busy, onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(Ink.AmberSoft),
            contentAlignment = Alignment.Center,
        ) {
            GlyphIcon(glyph, tint = Ink.Amber, size = 16.dp)
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Ink.Text, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, maxLines = 1)
            Spacer(Modifier.height(3.dp))
            Text(
                if (busy) "执行中…" else sub,
                color = Ink.Dim2,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun openShizukuDownload() {
    val ctx = dev.amber.control.App.instance
    runCatching {
        val i = android.content.Intent(
            android.content.Intent.ACTION_VIEW,
            android.net.Uri.parse("https://shizuku.rikka.app/download/")
        ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(i)
    }
}

private fun openShizuku(vm: MainViewModel) {    val app = dev.amber.control.App.instance
    val intent = app.packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api")
    if (intent != null) {
        intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { app.startActivity(intent) }
    } else {
        vm.toast = "没有检测到 Shizuku，请先安装"
    }
}
