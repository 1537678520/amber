package dev.amber.control.ui

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.amber.control.AppFilter
import dev.amber.control.BuildConfig
import dev.amber.control.MainViewModel
import dev.amber.control.i18n.L
import dev.amber.control.core.AppEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun AppsScreen(vm: MainViewModel) {
    // 从系统设置里授权「获取应用列表」后切回来，自动重读一次
    LaunchedEffect(Unit) {
        if (!vm.loading && vm.apps.size <= 2) vm.reload()
    }

    Column(Modifier.fillMaxSize()) {

        // 搜索
        Row(
            Modifier
                .padding(horizontal = 20.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Ink.Surface)
                .border(1.dp, Ink.Line, RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlyphIcon(Glyph.Search, tint = Ink.Dim2, size = 15.dp)
            Spacer(Modifier.width(10.dp))
            BasicTextField(
                value = vm.query,
                onValueChange = { vm.query = it },
                singleLine = true,
                textStyle = TextStyle(color = Ink.Text, fontSize = 13.5.sp),
                cursorBrush = SolidColor(Ink.Amber),
                modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    Box {
                        if (vm.query.isEmpty()) {
                            Text("搜索应用名或包名", color = Ink.Dim2, fontSize = 13.5.sp)
                        }
                        inner()
                    }
                },
            )
            if (vm.query.isNotEmpty()) {
                Spacer(Modifier.width(8.dp))
                GlyphIcon(
                    Glyph.Close, tint = Ink.Dim2, size = 13.dp,
                    modifier = Modifier.clickable { vm.query = "" },
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // 筛选 + 选择
        Row(
            Modifier.padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AppFilter.values().forEach { f ->
                FilterChip(
                    text = L(f.zh, f.en),
                    selected = vm.filter == f,
                    onClick = { vm.filter = f },
                )
            }
            Spacer(Modifier.weight(1f))
            if (vm.proUnlocked) {
                Text(
                    if (vm.selectMode) "取消" else "选择",
                    color = if (vm.selectMode) Ink.Amber else Ink.Dim,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.clickable {
                        if (vm.selectMode) vm.exitSelect() else vm.enterSelect()
                    },
                )
            } else {
                Text(
                    "${vm.visible.size}",
                    color = Ink.Dim2,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        // 标签筛选
        val tagRow = vm.tags.keys.sorted()
        if (tagRow.isNotEmpty()) {
            androidx.compose.foundation.lazy.LazyRow(
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    FilterChip(
                        text = L("全部", "All"),
                        selected = vm.activeTag == null,
                        onClick = { vm.activeTag = null },
                    )
                }
                items(tagRow.size) { i ->
                    val t = tagRow[i]
                    FilterChip(
                        text = "$t ${vm.tags[t]?.size ?: 0}",
                        selected = vm.activeTag == t,
                        onClick = { vm.activeTag = if (vm.activeTag == t) null else t },
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        if (!vm.loading && vm.apps.size <= 2) {
            Row(
                Modifier
                    .padding(horizontal = 20.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Ink.AmberSoft)
                    .border(1.dp, Ink.Amber.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                    .padding(14.dp),
            ) {
                GlyphIcon(Glyph.Warn, tint = Ink.Amber, size = 15.dp)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        "系统限制了应用列表读取",
                        color = Ink.Amber,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "现在只能看到琥珀自己。去 设置 → 隐私保护 → 权限管理 → 特殊权限 → 获取应用列表，允许琥珀，然后回到这里下拉刷新。",
                        color = Ink.Dim,
                        fontSize = 11.sp,
                        lineHeight = 17.sp,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 110.dp),
        ) {
            items(vm.visible, key = { it.pkg }) { e ->
                AppRow(vm, e)
                Hairline(color = Ink.Line.copy(alpha = 0.6f), modifier = Modifier.padding(start = 70.dp))
            }
        }

        if (vm.selectMode) {
            BatchBar(vm)
        }
    }
}

@Composable
private fun BatchBar(vm: MainViewModel) {
    val n = vm.selected.size
    val busy = vm.busy == "__batch__"
    Column {
        Hairline(color = Ink.Line2)
        Row(
            Modifier
                .fillMaxWidth()
                .background(Ink.Surface)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "$n 已选",
                color = Ink.Text,
                fontSize = 13.sp,
                fontFamily = FontFamily.Monospace,
            )
            Spacer(Modifier.width(12.dp))
            Text(
                "全选",
                color = Ink.Dim,
                fontSize = 11.5.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { vm.selectAllVisible() }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
            Spacer(Modifier.weight(1f))
            if (busy) {
                Text("执行中…", color = Ink.Amber, fontSize = 12.sp)
            } else {
                Text(
                    "解冻",
                    color = Ink.Dim,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Ink.Surface2)
                        .clickable(enabled = n > 0) { vm.batchApply(false) }
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "冻结所选",
                    color = if (n > 0) Color(0xFF100C04) else Ink.Dim2,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (n > 0) Ink.Amber else Ink.Surface2)
                        .clickable(enabled = n > 0) { vm.batchApply(true) }
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                )
            }
        }
    }
}

@Composable
private fun FilterChip(text: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(CircleShape)
            .background(if (selected) Ink.AmberSoft else Color.Transparent)
            .border(1.dp, if (selected) Ink.Amber.copy(alpha = 0.45f) else Ink.Line, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(
            text,
            color = if (selected) Ink.Amber else Ink.Dim,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
        )
    }
}

@Composable
fun AppIconOf(vm: MainViewModel, pkg: String, size: Int) {
    val bmp by produceState<ImageBitmap?>(initialValue = null, pkg) {
        value = withContext(Dispatchers.IO) { vm.icon(pkg) }
    }
    Box(
        Modifier
            .size(size.dp)
            .clip(RoundedCornerShape((size * 0.28f).dp))
            .background(Ink.Surface2),
        contentAlignment = Alignment.Center,
    ) {
        bmp?.let {
            Image(bitmap = it, contentDescription = null, modifier = Modifier.size(size.dp))
        }
    }
}

@Composable
private fun AppRow(vm: MainViewModel, e: AppEntry) {
    val busy = vm.busy == e.pkg
    val picked = e.pkg in vm.selected
    Row(
        Modifier
            .fillMaxWidth()
            .background(if (picked) Ink.AmberSoft else Color.Transparent)
            .clickable {
                if (vm.selectMode) vm.toggleSelect(e.pkg) else vm.sheetPkg = e.pkg
            }
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (vm.selectMode) {
            Box(
                Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .border(1.dp, if (picked) Ink.Amber else Ink.Line2, CircleShape)
                    .background(if (picked) Ink.Amber else Color.Transparent),
                contentAlignment = Alignment.Center,
            ) {
                if (picked) GlyphIcon(Glyph.Check, tint = Color(0xFF100C04), size = 11.dp, stroke = 2.dp)
            }
            Spacer(Modifier.width(12.dp))
        }

        AppIconOf(vm, e.pkg, 38)

        Spacer(Modifier.width(12.dp))

        Column(Modifier.weight(1f)) {
            Text(
                e.label,
                color = if (e.enabled) Ink.Text else Ink.Dim,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                e.pkg,
                color = Ink.Dim2,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(Modifier.width(10.dp))

        when {
            busy -> Text("…", color = Ink.Amber, fontSize = 14.sp)
            !e.enabled -> Pill("已冻结", Ink.Amber, bg = Ink.AmberSoft)
            e.suspended -> Pill("已挂起", Ink.Red, bg = Ink.RedSoft)
            e.system -> Text("系统", color = Ink.Dim2, fontSize = 10.sp, letterSpacing = 0.8.sp)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppSheet(vm: MainViewModel) {
    val e = vm.entry(vm.sheetPkg) ?: return
    var confirmClear by remember(e.pkg) { mutableStateOf(false) }
    var confirmFreeze by remember(e.pkg) { mutableStateOf(false) }
    val pro = vm.proUnlocked
    LaunchedEffect(e.pkg, pro) { if (pro) vm.loadOps(e.pkg) }

    ModalBottomSheet(
        onDismissRequest = { vm.sheetPkg = null },
        containerColor = Ink.Surface2,
        contentColor = Ink.Text,
        dragHandle = {
            Box(Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .width(34.dp)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(Ink.Line2),
                )
            }
        },
    ) {
        Column(Modifier.padding(bottom = 28.dp)) {

            Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                AppIconOf(vm, e.pkg, 48)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(e.label, color = Ink.Text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        e.pkg,
                        color = Ink.Dim2,
                        fontSize = 10.5.sp,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Pill(
                    text = if (e.enabled) "运行中" else "已封存",
                    color = if (e.enabled) Ink.Green else Ink.Amber,
                    bg = if (e.enabled) Ink.GreenSoft else Ink.AmberSoft,
                    dot = true,
                )
            }

            Spacer(Modifier.height(18.dp))
            Hairline()

            // 弹层盖住了主界面的提示条，这里再显示一份，
            // 否则执行完什么都不显示，用户不知道成没成功。
            val hint = vm.toast
            if (hint != null) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(if (hint.startsWith("失败") || hint.contains("不支持")) Ink.Red else Ink.Green),
                    )
                    Spacer(Modifier.width(9.dp))
                    Text(
                        hint,
                        color = Ink.Text,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                    )
                }
                Hairline()
            }

            ActionRow(
                glyph = if (e.enabled) Glyph.Stop else Glyph.Power,
                title = if (e.enabled) "冻结应用" else "解冻应用",
                desc = if (e.enabled) "停用后图标变灰、无法启动，数据保留" else "恢复该应用的正常启动",
                tint = if (e.enabled) Ink.Amber else Ink.Text,
                trailing = {
                    if (vm.busy == e.pkg) Text("…", color = Ink.Amber, fontSize = 14.sp)
                },
            ) {
                when {
                    vm.isCritical(e) -> vm.toast = "${e.label} 是系统关键组件，拒绝冻结"
                    e.enabled && e.system -> confirmFreeze = true
                    else -> vm.toggleFreeze(e)
                }
            }

            ActionRow(
                glyph = Glyph.Bolt,
                title = "强行停止",
                desc = "结束该应用当前的全部进程",
            ) { vm.forceStop(e) }

            ActionRow(
                glyph = Glyph.Shield,
                title = "禁止后台运行",
                desc = "切断其后台活动与自启动",
            ) { vm.restrictBackground(e) }

            ActionRow(
                glyph = Glyph.Lock,
                title = "撤销全部危险权限",
                desc = "逐项回收，保留应用数据",
            ) { vm.revokeAll(e) }

            if (pro) {
                Hairline()
                Column(Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Caps("隐私开关")
                        Spacer(Modifier.width(8.dp))
                        Pill("PRO", Ink.Amber, bg = Ink.AmberSoft)
                        Spacer(Modifier.weight(1f))
                        if (vm.opsLoading) {
                            Text("读取中…", color = Ink.Dim2, fontSize = 10.sp)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    vm.privacyOps.forEach { (op, pair) ->
                        val label = L(pair.first, pair.second)
                        val allowed = vm.opsState[op] ?: true
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = !vm.opsLoading) { vm.setOp(e.pkg, op, !allowed) }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                label,
                                color = Ink.Text,
                                fontSize = 13.sp,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                if (allowed) "允许" else "已限制",
                                color = if (allowed) Ink.Dim else Ink.Green,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (allowed) Ink.Surface2 else Ink.GreenSoft)
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "点击切换。部分机型会阉割个别 op，失败会有提示。",
                        color = Ink.Dim2,
                        fontSize = 10.sp,
                        lineHeight = 15.sp,
                    )
                }
            }

            if (pro) {
                Hairline()
                Column(Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
                    Caps("待机分组")
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "决定系统给这个应用多少后台资源。受限最省电，活跃最不容易被清理。",
                        color = Ink.Dim2,
                        fontSize = 10.5.sp,
                        lineHeight = 16.sp,
                    )
                    Spacer(Modifier.height(12.dp))
                    listOf(
                        listOf("active" to "活跃", "working_set" to "工作集", "frequent" to "常用"),
                        listOf("rare" to "偶尔", "restricted" to "受限"),
                    ).forEach { rowItems ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            rowItems.forEach { (bucket, label) ->
                                Box(
                                    Modifier
                                        .clip(CircleShape)
                                        .background(Ink.Surface)
                                        .border(1.dp, Ink.Line2, CircleShape)
                                        .clickable { vm.setStandby(e.pkg, bucket) }
                                        .padding(horizontal = 14.dp, vertical = 7.dp),
                                ) {
                                    Text(label, color = Ink.Text, fontSize = 12.sp)
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }

            Hairline()

            ActionRow(
                glyph = Glyph.Copy,
                title = "复制包名",
                tint = Ink.Dim,
                onClick = { vm.copy(e.pkg) },
            )

            ActionRow(
                glyph = Glyph.Trash,
                title = "清除全部数据",
                desc = "不可恢复",
                danger = true,
                onClick = { confirmClear = true },
            )
        }
    }

    if (confirmFreeze) {
        AlertDialog(
            onDismissRequest = { confirmFreeze = false },
            containerColor = Ink.Surface2,
            titleContentColor = Ink.Text,
            textContentColor = Ink.Dim,
            title = { Text("冻结系统应用？", fontSize = 17.sp, fontWeight = FontWeight.SemiBold) },
            text = {
                Text(
                    "${e.label} 属于系统应用。冻结后可能影响依赖它的功能，严重时会让桌面或输入法异常。",
                    fontSize = 13.sp,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmFreeze = false
                    vm.toggleFreeze(e)
                }) { Text("仍然冻结", color = Ink.Amber) }
            },
            dismissButton = {
                TextButton(onClick = { confirmFreeze = false }) { Text("取消", color = Ink.Dim) }
            },
        )
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            containerColor = Ink.Surface2,
            titleContentColor = Ink.Text,
            textContentColor = Ink.Dim,
            title = { Text("清除数据？", fontSize = 17.sp, fontWeight = FontWeight.SemiBold) },
            text = { Text("${e.label} 的登录状态、本地文件与设置都会被删除，且无法恢复。", fontSize = 13.sp) },
            confirmButton = {
                TextButton(onClick = {
                    confirmClear = false
                    vm.clearData(e)
                }) { Text("确认清除", color = Ink.Red) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("取消", color = Ink.Dim) }
            },
        )
    }
}
