package dev.amber.control.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.amber.control.AppFilter
import dev.amber.control.MainViewModel
import dev.amber.control.i18n.L

@Composable
fun RunningScreen(vm: MainViewModel) {
    LaunchedEffect(Unit) { vm.refreshRuntime() }

    val fgList = vm.foregrounds
    val fgSet = fgList.toSet()
    val background = (vm.running - fgSet).mapNotNull { p -> vm.entry(p) }
        .sortedBy { it.label }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Caps(L("运行状态", "RUNNING"))
                Spacer(Modifier.height(5.dp))
                Text(
                    L("${background.size} 个后台", "${background.size} in background"),
                    color = Ink.Text, fontSize = 17.sp, fontWeight = FontWeight.Medium,
                )
            }
            Box(
                Modifier.size(38.dp).clip(CircleShape).background(Ink.Surface)
                    .border(1.dp, Ink.Line, CircleShape)
                    .clickable { vm.refreshRuntime() },
                contentAlignment = Alignment.Center,
            ) {
                GlyphIcon(
                    Glyph.Refresh,
                    tint = if (vm.refreshingRuntime) Ink.Amber else Ink.Dim,
                    size = 16.dp,
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (fgList.isNotEmpty()) {
                items(fgList, key = { "fg-$it" }) { pkg ->
                    val e = vm.entry(pkg)
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                            .background(Ink.AmberSoft)
                            .border(1.dp, Ink.Amber.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                            .padding(14.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(6.dp).clip(CircleShape).background(Ink.Amber))
                            Spacer(Modifier.width(8.dp))
                            Caps(
                                if (fgList.size > 1) L("前台 ${fgList.indexOf(pkg) + 1}", "FOREGROUND ${fgList.indexOf(pkg) + 1}")
                                else L("当前前台", "FOREGROUND"),
                                Ink.Amber,
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AppIconOf(vm, pkg, 38)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    e?.label ?: pkg, color = Ink.Text, fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Medium, maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    pkg, color = Ink.Dim2, fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace, maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            if (background.isEmpty()) {
                item {
                    Panel(padding = 18.dp) {
                        Text(
                            L("没有其他后台应用", "Nothing else running"),
                            color = Ink.Text, fontSize = 13.5.sp,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            L("点右上角刷新，或先打开几个应用再回来。", "Tap refresh, or open some apps first."),
                            color = Ink.Dim2, fontSize = 11.sp, lineHeight = 16.sp,
                        )
                    }
                }
            }

            items(background, key = { it.pkg }) { e ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                        .background(Ink.Surface)
                        .clickable { vm.sheetPkg = e.pkg }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppIconOf(vm, e.pkg, 34)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            e.label, color = Ink.Text, fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium, maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            e.pkg, color = Ink.Dim2, fontSize = 9.5.sp,
                            fontFamily = FontFamily.Monospace, maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        L("停止", "Stop"), color = Ink.Amber, fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.clip(RoundedCornerShape(8.dp))
                            .clickable { vm.forceStop(e) }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }
        }
    }
}
