package dev.amber.control

import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.amber.control.i18n.L
import dev.amber.control.ui.AmberTheme
import dev.amber.control.ui.AppSheet
import dev.amber.control.ui.AboutScreen
import dev.amber.control.ui.AppsScreen
import dev.amber.control.ui.Glyph
import dev.amber.control.ui.GlyphIcon
import dev.amber.control.ui.GuideScreen
import dev.amber.control.ui.Hairline
import dev.amber.control.ui.Ink
import dev.amber.control.ui.LicenseScreen
import dev.amber.control.ui.LogsScreen
import dev.amber.control.ui.OverviewScreen
import dev.amber.control.ui.PermsScreen
import dev.amber.control.ui.RunningScreen
import dev.amber.control.ui.TamperedScreen
import dev.amber.control.ui.ToolsScreen
import kotlinx.coroutines.delay
import rikka.shizuku.Shizuku

class MainActivity : ComponentActivity() {

    private val vm: MainViewModel by viewModels()

    private val permissionListener =
        Shizuku.OnRequestPermissionResultListener { _, grant ->
            vm.onPermissionResult(grant == PackageManager.PERMISSION_GRANTED)
        }

    private val binderListener = Shizuku.OnBinderReceivedListener {
        vm.onShizukuChanged()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        runCatching {
            Shizuku.addRequestPermissionResultListener(permissionListener)
            Shizuku.addBinderReceivedListener(binderListener)
        }
        setContent {
            AmberTheme {
                Root(vm)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        vm.refreshShizuku()
    }

    override fun onDestroy() {
        runCatching {
            Shizuku.removeRequestPermissionResultListener(permissionListener)
            Shizuku.removeBinderReceivedListener(binderListener)
        }
        super.onDestroy()
    }
}

@Composable
fun Root(vm: MainViewModel) {
    Box(Modifier.fillMaxSize().background(Ink.Bg)) {
        if (vm.tampered) {
            // 被重新签名过：什么都不做，只解释为什么
            TamperedScreen(vm)
        } else if (vm.showAbout) {
            AboutScreen(vm)
        } else if (vm.showGuide) {
            // 说明是独立路由：打开时不渲染主界面，避免两层头部互相干扰
            GuideScreen(vm)
        } else {
            Column(Modifier.fillMaxSize().statusBarsPadding()) {
                Header(vm)
                Box(Modifier.weight(1f)) {
                    when (vm.tab) {
                        Tab.Overview -> OverviewScreen(vm)
                        Tab.Running -> RunningScreen(vm)
                        Tab.Apps -> AppsScreen(vm)
                        Tab.Perms -> PermsScreen(vm)
                        Tab.Tools -> ToolsScreen(vm)
                        Tab.Logs -> LogsScreen(vm)
                    }
                }
            }

            AmberBar(vm, Modifier.align(Alignment.BottomCenter))
            ToastHost(vm, Modifier.align(Alignment.BottomCenter))

            AppSheet(vm)
        }

        if (vm.showActivation) LicenseScreen(vm)
    }

    BackHandler(enabled = vm.showActivation) { vm.showActivation = false }
    BackHandler(enabled = vm.showAbout) { vm.showAbout = false }
    BackHandler(enabled = !vm.tampered && vm.showGuide) { vm.showGuide = false }
    BackHandler(enabled = !vm.tampered && !vm.showGuide && vm.sheetPkg != null) { vm.sheetPkg = null }
}

@Composable
private fun Header(vm: MainViewModel) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 14.dp, top = 10.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AmberMark(20.dp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                L("琥珀", "Amber"),
                color = Ink.Text,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 3.sp,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                "SHIZUKU CONSOLE",
                color = Ink.Dim2,
                fontSize = 7.5.sp,
                letterSpacing = 2.4.sp,
            )
        }

        Box(
            Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(
                    when {
                        vm.ready && vm.granted -> Ink.Green
                        vm.ready -> Ink.Amber
                        else -> Ink.Red
                    }
                ),
        )
        Spacer(Modifier.width(14.dp))
        Box(
            Modifier
                .size(34.dp)
                .clip(CircleShape)
                .border(1.dp, Ink.Line, CircleShape)
                .clickable { vm.showAbout = true },
            contentAlignment = Alignment.Center,
        ) {
            GlyphIcon(Glyph.Gear, tint = Ink.Dim, size = 15.dp)
        }
    }
}

@Composable
private fun AmberMark(size: androidx.compose.ui.unit.Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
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
}

@Composable
private fun AmberBar(vm: MainViewModel, modifier: Modifier = Modifier) {
    Column(
        modifier
            .fillMaxWidth()
            .background(Ink.Bg.copy(alpha = 0.97f)),
    ) {
        Hairline()
        Row(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            Tab.values().filter { t -> t != Tab.Tools || vm.proUnlocked }.forEach { t ->
                val selected = vm.tab == t
                Column(
                    Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { vm.tab = t }
                        .padding(horizontal = 18.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    GlyphIcon(
                        when (t) {
                            Tab.Overview -> Glyph.Grid
                            Tab.Running -> Glyph.Pulse
                            Tab.Apps -> Glyph.Layers
                            Tab.Perms -> Glyph.Shield
                            Tab.Tools -> Glyph.Bolt
                            Tab.Logs -> Glyph.Terminal
                        },
                        tint = if (selected) Ink.Amber else Ink.Dim2,
                        size = 17.dp,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        dev.amber.control.i18n.L(t.zh, t.en),
                        color = if (selected) Ink.Amber else Ink.Dim2,
                        fontSize = 9.5.sp,
                        letterSpacing = 0.6.sp,
                        fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                    )
                }
            }
        }
    }
}

@Composable
private fun ToastHost(vm: MainViewModel, modifier: Modifier = Modifier) {
    val t = vm.toast
    LaunchedEffect(t) {
        if (t != null) {
            delay(2200)
            vm.toast = null
        }
    }
    AnimatedVisibility(
        visible = t != null,
        modifier = modifier.padding(bottom = 92.dp),
        enter = fadeIn(),
        exit = fadeOut(),
    ) {
        Box(
            Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(Ink.Surface2)
                .border(1.dp, Ink.Line2, RoundedCornerShape(12.dp))
                .padding(horizontal = 14.dp, vertical = 9.dp),
        ) {
            Text(t ?: "", color = Ink.Text, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}
