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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.amber.control.BuildConfig
import dev.amber.control.MainViewModel
import dev.amber.control.core.Changelog
import dev.amber.control.i18n.L
import dev.amber.control.i18n.Locale_

@Composable
fun AboutScreen(vm: MainViewModel) {
    Column(Modifier.fillMaxSize().background(Ink.Bg).statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 12.dp, end = 20.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(38.dp).clip(CircleShape).clickable { vm.showAbout = false },
                contentAlignment = Alignment.Center,
            ) { GlyphIcon(Glyph.Chevron, tint = Ink.Dim, size = 15.dp, modifier = Modifier.rotate(180f)) }
            Spacer(Modifier.width(6.dp))
            Column(Modifier.weight(1f)) {
                Text(L("关于", "About"), color = Ink.Text, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(2.dp))
                Text("v${BuildConfig.VERSION_NAME}", color = Ink.Dim2, fontSize = 9.sp)
            }
        }
        Hairline()

        LazyColumn(
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("琥珀 Amber", color = Ink.Text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            L("基于 Shizuku 的应用冻结工具", "App freezer built on Shizuku"),
                            color = Ink.Dim, fontSize = 11.5.sp,
                        )
                    }
                    Box(
                        Modifier.clip(RoundedCornerShape(10.dp)).background(Ink.AmberSoft)
                            .clickable { vm.checkForUpdate() }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Text(
                            if (vm.checkingUpdate) L("检查中", "Checking") else L("检查更新", "Check update"),
                            color = Ink.Amber, fontSize = 11.5.sp, fontWeight = FontWeight.Medium,
                        )
                    }
                }
                val latest = vm.latestVersion
                if (latest != null && latest != BuildConfig.VERSION_NAME) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                            .background(Ink.AmberSoft).padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            L("新版本 $latest 可用", "Version $latest available"),
                            color = Ink.Amber, fontSize = 12.sp, modifier = Modifier.weight(1f),
                        )
                        Text(
                            L("查看", "Open"), color = Ink.Amber, fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clickable { openUrl(vm.releaseUrl) },
                        )
                    }
                }
            }

            item {
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                        .background(Ink.Surface).border(1.dp, Ink.Line, RoundedCornerShape(14.dp))
                        .padding(16.dp),
                ) {
                    Caps(L("语言", "LANGUAGE"))
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            Triple(Locale_.MODE_SYSTEM, L("跟随系统", "System"), "A"),
                            Triple(Locale_.MODE_ZH, "中文", "中"),
                            Triple(Locale_.MODE_EN, "English", "EN"),
                        ).forEach { (m, label, _) ->
                            val on = Locale_.mode.value == m
                            Box(
                                Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                                    .background(if (on) Ink.AmberSoft else Ink.Surface2)
                                    .border(1.dp, if (on) Ink.Amber.copy(alpha = 0.45f) else Ink.Line2,
                                        RoundedCornerShape(10.dp))
                                    .clickable {
                                        Locale_.set(dev.amber.control.App.instance, m)
                                    }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    label,
                                    color = if (on) Ink.Amber else Ink.Dim,
                                    fontSize = 12.sp,
                                    fontWeight = if (on) FontWeight.Medium else FontWeight.Normal,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        L("切换立即生效，不需要重启", "Takes effect immediately, no restart"),
                        color = Ink.Dim2, fontSize = 10.sp,
                    )
                }
            }

            item { Caps(L("更新日志", "CHANGELOG")) }

            items(Changelog.all.size) { i ->
                val r = Changelog.all[i]
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                        .background(Ink.Surface).border(1.dp, Ink.Line, RoundedCornerShape(14.dp))
                        .padding(14.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "v${r.version}", color = Ink.Amber, fontSize = 12.5.sp,
                            fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Medium,
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(r.date, color = Ink.Dim2, fontSize = 10.sp)
                        Spacer(Modifier.weight(1f))
                        if (i == 0) Pill("NEW", Ink.Amber, bg = Ink.AmberSoft)
                    }
                    Spacer(Modifier.height(10.dp))
                    r.items.forEach { (zh, en) ->
                        Row(Modifier.padding(bottom = 6.dp), verticalAlignment = Alignment.Top) {
                            Box(Modifier.padding(top = 6.dp).size(4.dp).clip(CircleShape).background(Ink.Amber))
                            Spacer(Modifier.width(8.dp))
                            Text(L(zh, en), color = Ink.Dim, fontSize = 11.5.sp, lineHeight = 17.sp)
                        }
                    }
                }
            }

            item { Caps(L("更新日志", "CHANGELOG")) }

            items(Changelog.all.size) { i ->
                val r = Changelog.all[i]
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                        .background(Ink.Surface).border(1.dp, Ink.Line, RoundedCornerShape(14.dp))
                        .padding(14.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "v${r.version}", color = Ink.Amber, fontSize = 12.5.sp,
                            fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Medium,
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(r.date, color = Ink.Dim2, fontSize = 10.sp)
                        Spacer(Modifier.weight(1f))
                        if (i == 0) Pill("NEW", Ink.Amber, bg = Ink.AmberSoft)
                    }
                    Spacer(Modifier.height(10.dp))
                    r.items.forEach { (zh, en) ->
                        Row(Modifier.padding(bottom = 6.dp), verticalAlignment = Alignment.Top) {
                            Box(Modifier.padding(top = 6.dp).size(4.dp).clip(CircleShape).background(Ink.Amber))
                            Spacer(Modifier.width(8.dp))
                            Text(L(zh, en), color = Ink.Dim, fontSize = 11.5.sp, lineHeight = 17.sp)
                        }
                    }
                }
            }

            item {
                Text(
                    "MIT License · github.com/1537678520/amber",
                    color = Ink.Dim2, fontSize = 10.sp, fontFamily = FontFamily.Monospace,
                    modifier = Modifier.clickable {
                        openUrl("https://github.com/1537678520/amber")
                    },
                )
            }
        }
    }
}

private fun openUrl(url: String?) {
    if (url.isNullOrEmpty()) return
    val ctx = dev.amber.control.App.instance
    runCatching {
        ctx.startActivity(
            android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
