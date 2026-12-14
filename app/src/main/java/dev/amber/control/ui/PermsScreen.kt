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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.amber.control.MainViewModel
import dev.amber.control.core.PermApp

@Composable
fun PermsScreen(vm: MainViewModel) {
    val expanded = remember { mutableStateMapOf<String, Boolean>() }

    LaunchedEffect(Unit) {
        if (vm.perms.isEmpty() && !vm.scanning) vm.scanPerms()
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Caps("PERMISSION AUDIT")
                Spacer(Modifier.height(5.dp))
                Text(
                    if (vm.scanning) "正在审计…" else "${vm.perms.size} 个应用 · ${vm.dangerCount} 项授权",
                    color = Ink.Text,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
            Box(
                Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Ink.Surface)
                    .border(1.dp, Ink.Line, CircleShape)
                    .clickable { vm.scanPerms() },
                contentAlignment = Alignment.Center,
            ) {
                GlyphIcon(Glyph.Refresh, tint = if (vm.scanning) Ink.Amber else Ink.Dim, size = 16.dp)
            }
        }

        Spacer(Modifier.height(12.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (vm.perms.isEmpty() && !vm.scanning) {
                item {
                    Panel(padding = 18.dp) {
                        Text(L("没有可展示的授权记录", "No permissions to show"), color = Ink.Text, fontSize = 14.sp)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "先点右上角刷新，或到「应用」里撤销某项权限后再回来。",
                            color = Ink.Dim,
                            fontSize = 11.5.sp,
                            lineHeight = 17.sp,
                        )
                    }
                }
            }

            items(vm.perms, key = { it.pkg }) { p ->
                PermCard(
                    vm = vm,
                    p = p,
                    open = expanded[p.pkg] == true,
                    onToggle = { expanded[p.pkg] = !(expanded[p.pkg] ?: false) },
                )
            }
        }
    }
}

@Composable
private fun PermCard(vm: MainViewModel, p: PermApp, open: Boolean, onToggle: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Ink.Surface)
            .border(1.dp, Ink.Line, RoundedCornerShape(16.dp)),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIconOf(vm, p.pkg, 32)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    p.label,
                    color = Ink.Text,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    p.pkg,
                    color = Ink.Dim2,
                    fontSize = 9.5.sp,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Pill("${p.grantedCount}", Ink.Amber, bg = Ink.AmberSoft)
            Spacer(Modifier.width(8.dp))
            GlyphIcon(Glyph.Chevron, tint = Ink.Dim2, size = 13.dp)
        }

        if (open) {
            Hairline()
            p.rows.filter { it.granted }.forEach { row ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(Ink.Red),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        row.short,
                        color = Ink.Dim,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        if (vm.busy == p.pkg) "…" else L("撤销", "Revoke"),
                        color = Ink.Amber,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { vm.revokeOne(p, row.perm) }
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}
