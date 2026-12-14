package dev.amber.control.ui

import dev.amber.control.i18n.L
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.amber.control.MainViewModel
import dev.amber.control.core.ThomeCrypto

/**
 * 卡密版的授权页。免费版不会走到这里。
 */
@Composable
fun LicenseScreen(vm: MainViewModel) {
    var key by remember { mutableStateOf("") }

    Column(
        Modifier
            .fillMaxSize()
            .background(Ink.Bg)
            .statusBarsPadding()
            .padding(horizontal = 26.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Canvas(Modifier.size(30.dp)) {
            val w = size.width
            val h = size.height
            val outer = Path().apply {
                moveTo(w * 0.5f, 0f); lineTo(w, h * 0.5f); lineTo(w * 0.5f, h); lineTo(0f, h * 0.5f); close()
            }
            drawPath(outer, Ink.Amber)
            val inner = Path().apply {
                moveTo(w * 0.5f, h * 0.3f); lineTo(w * 0.7f, h * 0.5f)
                lineTo(w * 0.5f, h * 0.7f); lineTo(w * 0.3f, h * 0.5f); close()
            }
            drawPath(inner, Ink.Bg)
        }

        Spacer(Modifier.height(20.dp))

        Text(
            "升级到 Pro",
            color = Ink.Text,
            fontSize = 21.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 1.sp,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            "输入卡密解锁进阶功能。不升级也能用全部基础能力——冻结、权限审计、命令日志一个不少。",
            color = Ink.Dim,
            fontSize = 13.sp,
            lineHeight = 21.sp,
        )

        Spacer(Modifier.height(24.dp))

        // 设备码
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Ink.Surface)
                .border(1.dp, Ink.Line, RoundedCornerShape(14.dp))
                .padding(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Caps("本机设备码")
                    Spacer(Modifier.height(6.dp))
                    Text(
                        vm.deviceCode,
                        color = Ink.Text,
                        fontSize = 14.sp,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 0.6.sp,
                    )
                }
                GlyphIcon(
                    Glyph.Copy, tint = Ink.Dim, size = 15.dp,
                    modifier = Modifier.clickable { vm.copy(vm.deviceCode) },
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // 卡密输入
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Ink.Surface)
                .border(1.dp, Ink.Line, RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicTextField(
                value = key,
                onValueChange = { key = it },
                singleLine = true,
                textStyle = TextStyle(
                    color = Ink.Text,
                    fontSize = 14.sp,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 0.8.sp,
                ),
                cursorBrush = SolidColor(Ink.Amber),
                modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    Box {
                        if (key.isEmpty()) {
                            Text("输入卡密", color = Ink.Dim2, fontSize = 13.5.sp)
                        }
                        inner()
                    }
                },
            )
        }

        Spacer(Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LinkChip("购买卡密") { buyOrHint(vm) }
            LinkChip("从剪贴板粘贴") { pasteKey { key = it } }
        }

        Spacer(Modifier.height(14.dp))

        PrimaryButton(
            text = if (vm.activating) "正在验证…" else "激活",
            modifier = Modifier.fillMaxWidth(),
            enabled = !vm.activating && key.isNotBlank(),
        ) { vm.activateLicense(key) }

        vm.licenseMsg?.let { msg ->
            Spacer(Modifier.height(12.dp))
            Text(msg, color = Ink.Red, fontSize = 12.sp, lineHeight = 18.sp)
        }

        Spacer(Modifier.height(22.dp))

        Row(
            Modifier.clickable { vm.showActivation = false },
            verticalAlignment = Alignment.Top,
        ) {
            Box(Modifier.padding(top = 5.dp).size(4.dp).background(Ink.Line2))
            Spacer(Modifier.width(9.dp))
            Column {
                Text(
                    "不升级也不影响使用。",
                    color = Ink.Dim2,
                    fontSize = 11.sp,
                    lineHeight = 17.sp,
                )
                Spacer(Modifier.height(5.dp))
                Text(
                    "稍后再说 →",
                    color = Ink.Amber,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    textDecoration = TextDecoration.Underline,
                )
            }
        }

        // 协议原语自检：装完先看这一行，能立刻判断是不是算法层的问题
        val checks = remember { ThomeCrypto.selfTest() }
        val passed = checks.count { it.ok }
        Spacer(Modifier.height(24.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "加密自检",
                color = Ink.Dim2,
                fontSize = 10.sp,
                letterSpacing = 1.2.sp,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                "$passed/${checks.size}",
                color = if (passed == checks.size) Ink.Green else Ink.Red,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
            )
        }
        checks.filter { !it.ok }.forEach { c ->
            Text(
                "${c.name}: ${c.detail}",
                color = Ink.Red,
                fontSize = 9.5.sp,
                fontFamily = FontFamily.Monospace,
            )
        }
    }
}

/** 跳转到免费版；没装就给个提示 */
private fun openFreeVersion(vm: MainViewModel) {
    val ctx = dev.amber.control.App.instance
    val intent = ctx.packageManager.getLaunchIntentForPackage("dev.amber.control")
    if (intent != null) {
        intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        val ok = runCatching { ctx.startActivity(intent) }.isSuccess
        if (!ok) vm.toast = "无法打开免费版"
    } else {
        vm.toast = "没有检测到免费版，先安装「琥珀」"
    }
}

@Composable
private fun LinkChip(text: String, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Ink.Surface)
            .border(1.dp, Ink.Line2, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(text, color = Ink.Dim, fontSize = 12.sp)
    }
}

private fun buyOrHint(vm: MainViewModel) {
    val url = dev.amber.control.BuildConfig.BUY_URL
    if (url.isBlank()) {
        vm.licenseMsg = "作者还没设置购买地址，先找作者要卡密"
        return
    }
    val ctx = dev.amber.control.App.instance
    runCatching {
        ctx.startActivity(
            android.content.Intent(
                android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)
            ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}

private fun pasteKey(onText: (String) -> Unit) {
    val ctx = dev.amber.control.App.instance
    runCatching {
        val cm = ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE)
                as android.content.ClipboardManager
        val t = cm.primaryClip?.getItemAt(0)?.text?.toString()?.trim().orEmpty()
        if (t.isNotEmpty()) onText(t)
    }
}
