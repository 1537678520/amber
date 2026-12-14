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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.amber.control.BuildConfig
import dev.amber.control.MainViewModel
import dev.amber.control.core.Guard

private data class Section(
    val no: String,
    val title: String,
    val body: List<String>,
)

private val GUIDE = listOf(
    Section(
        "00", "这是什么",
        listOf(
            "琥珀是一个把 Android 应用「封存」起来的工具。被冻结的应用仍然占着存储，数据一条不少，但它无法启动、无法在后台运行、不会再有推送。需要的时候一条命令就能解冻，和没动过一样。",
        ),
    ),
    Section(
        "01", "为什么需要 Shizuku",
        listOf(
            "Android 上，一个普通应用没有资格停用另一个应用——这是系统的安全边界。原本只有两条路：Root，或者用数据线连电脑敲 adb。",
            "Shizuku 把 adb 的能力留在了手机里：它通过一次 adb 或 Root 启动一个常驻服务，之后普通应用就能借用它的 shell 身份下发命令。",
            "所以琥珀不需要 Root，也不修改系统分区。",
        ),
    ),
    Section(
        "02", "命令是怎么下发的",
        listOf(
            "琥珀自己几乎不申请任何系统权限。每次操作都是向 Shizuku 申请一个 shell 进程，执行一条命令，再把结果读回来。",
            "每一次调用都会记进「日志」：命令原文、退出码、耗时。失败也照记，不会静默吞掉。",
        ),
    ),
    Section(
        "03", "四个页面",
        listOf(
            "概览 —— 连接状态、三个关键数字、两个一键清理入口。",
            "应用 —— 搜索与筛选，点任意应用弹出操作单。",
            "权限 —— 自动审计谁拿着危险权限，可以逐项撤销。",
            "日志 —— 所有执行过的命令，按时间倒序。",
        ),
    ),
    Section(
        "04", "冻结与解冻",
        listOf(
            "冻结用的是系统级停用：应用图标变灰，点不开，也不会再收到推送或唤醒。",
            "它不是卸载。数据、登录状态、缓存全都还在，解冻之后立刻恢复原样。",
            "想找回已冻结的应用：在「应用」页切到「已冻结」筛选。",
        ),
    ),
    Section(
        "05", "强行停止 ≠ 冻结",
        listOf(
            "强行停止只是结束它当前的进程，应用随时能再启动，系统也可能把它拉回来。",
            "冻结是系统层面的：在解冻之前，谁都无法启动它。想让它彻底安静，用冻结。",
        ),
    ),
    Section(
        "06", "权限审计",
        listOf(
            "「权限」页会扫一遍所有应用，列出持有危险权限的那些——相机、位置、通讯录、麦克风之类。",
            "展开可以逐项撤销。撤销的是运行时权限，不会删除应用数据。",
            "部分系统应用的权限由系统固定，撤销会失败，日志里能看到退出码，属于正常。",
        ),
    ),
    Section(
        "07", "安全边界",
        listOf(
            "· 不会冻结桌面、系统 UI、设置、电话这类关键组件，界面层和命令层各拦一道。",
            "· 不会修改其他应用的数据，不做「免 Root 改数据」这类功能。",
            "· 没有网络权限，不联网、不上传任何东西。",
            "· 命令全部经 Shizuku，不写 system / vendor 分区，卸载即完全还原。",
        ),
    ),
    Section(
        "08", "加固说明",
        listOf(
            "琥珀的命令字符串在安装包里是不存在的。",
            "R8 full mode 把全部业务类重命名并塞进同一个包；真正的高危命令被拆成 2~4 字节的碎片加密，运行时由原生库里一个小小的字节码虚拟机拼出来。",
            "所以在 classes.dex 和 libambercore.so 里，都搜不到这类命令的明文。",
            "另外，签名指纹被烧进了原生库。包一旦被重新签名，琥珀会直接停掉所有特权操作，并告诉你它是被动过的。",
        ),
    ),
    Section(
        "09", "常见问题",
        listOf(
            "命令失败、退出码是负数？\n先确认 Shizuku 还在运行。Shizuku 服务被杀掉之后，需要重新启动一次。",
            "应用列表里只有琥珀自己？\n系统限制了「获取应用列表」。去 设置 → 隐私保护 → 权限管理 → 特殊权限 → 获取应用列表，把琥珀打开。",
            "冻结之后桌面找不到那个应用？\n这是正常的。到「应用 → 已冻结」里解冻即可。",
        ),
    ),
)

@Composable
fun GuideScreen(vm: MainViewModel) {
    Column(Modifier.fillMaxSize().background(Ink.Bg).statusBarsPadding()) {

        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 20.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .clickable { vm.showGuide = false },
                contentAlignment = Alignment.Center,
            ) {
                GlyphIcon(
                    Glyph.Chevron,
                    tint = Ink.Dim,
                    size = 15.dp,
                    modifier = Modifier.rotate(180f),
                )
            }
            Spacer(Modifier.width(6.dp))
            Column(Modifier.weight(1f)) {
                Text("使用说明", color = Ink.Text, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(2.dp))
                Text(
                    "原理 · 用法 · 边界",
                    color = Ink.Dim2,
                    fontSize = 9.sp,
                    letterSpacing = 1.6.sp,
                )
            }
            Pill("v${BuildConfig.VERSION_NAME}", Ink.Dim, bg = Ink.Surface)
        }

        Hairline()

        LazyColumn(
            contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 18.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(26.dp),
        ) {
            item {
                Column {
                    Text(
                        "把应用封进琥珀里。",
                        color = Ink.Text,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Light,
                        letterSpacing = 1.sp,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "下面这些看完，你就知道它为什么不需要 Root、为什么安全，以及每个按钮背后到底发生了什么。",
                        color = Ink.Dim,
                        fontSize = 12.5.sp,
                        lineHeight = 20.sp,
                    )
                }
            }

            items(GUIDE.size) { i ->
                val s = GUIDE[i]
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            s.no,
                            color = Ink.Amber,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 1.sp,
                        )
                        Spacer(Modifier.width(10.dp))
                        Box(
                            Modifier
                                .height(1.dp)
                                .width(18.dp)
                                .background(Ink.Line2),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            s.title,
                            color = Ink.Text,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    s.body.forEach { para ->
                        Text(
                            para,
                            color = Ink.Dim,
                            fontSize = 12.5.sp,
                            lineHeight = 21.sp,
                        )
                        Spacer(Modifier.height(10.dp))
                    }
                }
            }

            item {
                Panel(padding = 16.dp) {
                    Caps("关于")
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("特权通道", color = Ink.Dim2, fontSize = 11.sp)
                        Spacer(Modifier.weight(1f))
                        Text(
                            if (vm.ready && vm.granted) "Shizuku shell · uid ${vm.uid}" else "未就绪",
                            color = Ink.Text,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.height(9.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("原生加固", color = Ink.Dim2, fontSize = 11.sp)
                        Spacer(Modifier.weight(1f))
                        Text(
                            if (Guard.nativeReady()) "ambercore · 字节码 VM" else "未加载",
                            color = if (Guard.nativeReady()) Ink.Green else Ink.Red,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                        )
                    }
                    Spacer(Modifier.height(9.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("签名指纹", color = Ink.Dim2, fontSize = 11.sp)
                        Spacer(Modifier.weight(1f))
                        Text(
                            vm.signature().take(16) + "…",
                            color = Ink.Text,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Hairline()
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "版本 ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) · 单机运行，无网络权限",
                        color = Ink.Dim2,
                        fontSize = 10.5.sp,
                        lineHeight = 16.sp,
                    )
                }
            }
        }
    }
}
