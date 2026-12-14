package dev.amber.control.ui

import dev.amber.control.i18n.L
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.amber.control.MainViewModel
import dev.amber.control.core.OpLog
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val timeFmt = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

@Composable
fun LogsScreen(vm: MainViewModel) {
    val logs by OpLog.list.collectAsState()

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Caps("COMMAND TRACE")
                Spacer(Modifier.height(5.dp))
                Text(
                    "${logs.size} 次调用 · 全部经 Shizuku",
                    color = Ink.Text,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
            Text(
                L("清空", "Clear"),
                color = Ink.Dim,
                fontSize = 12.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(9.dp))
                    .clickable { OpLog.clear() }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            )
        }

        Spacer(Modifier.height(10.dp))

        if (logs.isEmpty()) {
            Column(Modifier.padding(20.dp)) {
                Panel(padding = 18.dp) {
                    Text(L("空的终端", "Empty terminal"), color = Ink.Text, fontSize = 14.sp)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "每一次冻结、授权、清理都会作为一条命令记录在这里，包括失败与退出码。",
                        color = Ink.Dim,
                        fontSize = 11.5.sp,
                        lineHeight = 17.sp,
                    )
                }
            }
            return@Column
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(logs, key = { it.id }) { e ->
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Ink.Surface)
                        .padding(14.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            timeFmt.format(Date(e.time)),
                            color = Ink.Dim2,
                            fontSize = 9.5.sp,
                            fontFamily = FontFamily.Monospace,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "exit ${e.code}",
                            color = if (e.ok) Ink.Green else Ink.Red,
                            fontSize = 9.5.sp,
                            fontFamily = FontFamily.Monospace,
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            "${e.ms}ms",
                            color = Ink.Dim2,
                            fontSize = 9.5.sp,
                            fontFamily = FontFamily.Monospace,
                        )
                    }
                    Spacer(Modifier.height(7.dp))
                    Row {
                        Text("$ ", color = Ink.Amber, fontSize = 11.5.sp, fontFamily = FontFamily.Monospace)
                        Text(
                            e.cmd,
                            color = Ink.Text,
                            fontSize = 11.5.sp,
                            fontFamily = FontFamily.Monospace,
                            lineHeight = 16.sp,
                        )
                    }
                    if (e.output.isNotEmpty()) {
                        Spacer(Modifier.height(5.dp))
                        Text(
                            e.output,
                            color = Ink.Dim,
                            fontSize = 10.5.sp,
                            fontFamily = FontFamily.Monospace,
                            lineHeight = 15.sp,
                            maxLines = 6,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
