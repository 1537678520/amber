package dev.amber.control.core

/**
 * 版本更新记录。应用内「关于」页展示，发版时同步到 GitHub Release。
 * items 是「中文、英文」对照的短句列表。
 */
data class ReleaseNote(
    val version: String,
    val date: String,
    val items: List<Pair<String, String>>,
)

object Changelog {

    private fun p(zh: String, en: String) = Pair(zh, en)

    val all: List<ReleaseNote> = listOf(
        ReleaseNote(
            "1.4.0", "2026-12-14",
            listOf(
                p("运行状态：新增前台 / 后台应用视图", "Running state: foreground and background apps"),
                p("标签分组：给应用打标签，快速筛选", "Custom tags to group and filter apps"),
                p("暂停应用：冻结之外的第二种封存方式", "Suspend as a lighter alternative to freezing"),
                p("延时冻结：设定时间后自动冻结", "Delayed freeze after a chosen delay"),
                p("语言切换：关于页可手动切中英", "Manual Chinese / English switch in About"),
                p("更新日志：应用内查看版本变更", "In-app changelog"),
            ),
        ),
        ReleaseNote(
            "1.3.0", "2026-12-07",
            listOf(
                p("中英双语：界面跟随系统语言", "Bilingual UI following system language"),
            ),
        ),
        ReleaseNote(
            "1.2.0", "2026-12-03",
            listOf(
                p("签名自校验：包被重签时停用特权操作", "Signature check blocks repackaged builds"),
                p("运行中抽检：每 7 次命令校验一次", "Runtime probe every 7 commands"),
            ),
        ),
    )

    fun latest(): ReleaseNote = all.first()
}
