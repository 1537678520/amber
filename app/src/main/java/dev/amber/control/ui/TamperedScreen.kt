package dev.amber.control.ui

import dev.amber.control.i18n.L
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.amber.control.MainViewModel

/**
 * 包被重新签名时的拦截页。
 * 不闪退、不误导：明确告诉用户发生了什么，以及为什么所有功能都停了。
 */
@Composable
fun TamperedScreen(vm: MainViewModel) {
    Column(
        Modifier
            .fillMaxSize()
            .background(Ink.Bg)
            .statusBarsPadding()
            .padding(horizontal = 28.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Canvas(Modifier.size(34.dp)) {
            val w = size.width
            val h = size.height
            val outer = Path().apply {
                moveTo(w * 0.5f, 0f); lineTo(w, h * 0.5f); lineTo(w * 0.5f, h); lineTo(0f, h * 0.5f); close()
            }
            drawPath(outer, Ink.Red)
            val inner = Path().apply {
                moveTo(w * 0.5f, h * 0.3f); lineTo(w * 0.7f, h * 0.5f)
                lineTo(w * 0.5f, h * 0.7f); lineTo(w * 0.3f, h * 0.5f); close()
            }
            drawPath(inner, Ink.Bg)
        }

        Spacer(Modifier.height(22.dp))

        Text(
            "签名校验失败",
            color = Ink.Text,
            fontSize = 22.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 1.sp,
        )

        Spacer(Modifier.height(14.dp))

        Text(
            "这个安装包不是由琥珀的官方密钥签名的。",
            color = Ink.Dim,
            fontSize = 13.sp,
            lineHeight = 22.sp,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "它可能被人重新打包、改过代码，或者被塞进了别的东西。为了防止这些改动生效，所有特权操作已经停止。",
            color = Ink.Dim,
            fontSize = 13.sp,
            lineHeight = 22.sp,
        )

        Spacer(Modifier.height(26.dp))

        Column(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp)
                .background(Ink.Surface)
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Text("当前安装包签名", color = Ink.Dim2, fontSize = 10.sp, letterSpacing = 1.2.sp)
            Spacer(Modifier.height(6.dp))
            Text(
                vm.signature().take(32) + "…",
                color = Ink.Red,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
            )
        }

        Spacer(Modifier.height(22.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(4.dp)
                    .background(Ink.Amber),
            )
            Spacer(Modifier.width(9.dp))
            Text(
                "请从原发布渠道重新下载安装",
                color = Ink.Dim,
                fontSize = 12.sp,
            )
        }
    }
}
