package dev.amber.control

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.amber.control.core.AppEntry
import dev.amber.control.i18n.L
import dev.amber.control.core.AppRepo
import dev.amber.control.core.CmdResult
import dev.amber.control.core.Guard
import dev.amber.control.core.NextRun
import dev.amber.control.core.Tags
import dev.amber.control.core.License
import dev.amber.control.core.ThomeClient
import dev.amber.control.core.Ops
import dev.amber.control.core.PermApp
import dev.amber.control.core.Shell
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class Tab(val zh: String, val en: String) {
    Overview("概览", "Overview"),
    Running("运行", "Running"),
    Apps("应用", "Apps"),
    Perms("权限", "Permissions"),
    Tools("调校", "Tweaks"),
    Logs("日志", "Logs");
}

/** 当前语言下的标签 */
val Tab.label: String get() = dev.amber.control.i18n.L(zh, en)

enum class AppFilter(val zh: String, val en: String) {
    All("全部", "All"),
    Frozen("已冻结", "Frozen"),
    PendingFreeze("待冻结", "Queued"),
    Suspended("已暂停", "Suspended"),
    PendingSuspend("待暂停", "Queued"),
    User("用户", "User"),
    System("系统", "System");
}

/** 外层分类：全部 / 冻结 / 暂停 / 用户 / 系统 */
enum class AppGroup(val zh: String, val en: String) {
    All("全部", "All"),
    Freeze("冻结", "Freeze"),
    Suspend("暂停", "Suspend"),
    User("用户", "User"),
    System("系统", "System");

    /** 这个分类下的子标签；空表示没有下级 */
    fun subs(): List<Pair<String, AppFilter>> = when (this) {
        Freeze -> listOf("已冻结" to AppFilter.Frozen, "待冻结" to AppFilter.PendingFreeze)
        Suspend -> listOf("已暂停" to AppFilter.Suspended, "待暂停" to AppFilter.PendingSuspend)
        else -> emptyList()
    }
}

val AppFilter.label: String get() = L(zh, en)

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = AppRepo(app)

    var tab by mutableStateOf(Tab.Overview)
    var apps by mutableStateOf<List<AppEntry>>(emptyList())
        private set
    var loading by mutableStateOf(true)
        private set
    var query by mutableStateOf("")
    var group by mutableStateOf(AppGroup.All)
    /** 点开「冻结」「暂停」后的子标签；null 表示显示该组全部 */
    var sub by mutableStateOf<AppFilter?>(null)

    var filter: AppFilter
        get() = sub ?: when (group) {
            AppGroup.Freeze -> AppFilter.Frozen
            AppGroup.Suspend -> AppFilter.Suspended
            AppGroup.User -> AppFilter.User
            AppGroup.System -> AppFilter.System
            AppGroup.All -> AppFilter.All
        }
        set(v) { sub = v }

    var ready by mutableStateOf(false)
        private set
    var granted by mutableStateOf(false)
        private set
    var version by mutableStateOf(0)
        private set
    var uid by mutableStateOf(-1)
        private set

    var perms by mutableStateOf<List<PermApp>>(emptyList())
        private set
    var scanning by mutableStateOf(false)
        private set

    /** 正在执行操作的目标（包名，或 "__all__"） */
    var busy by mutableStateOf<String?>(null)
        private set
    var toast by mutableStateOf<String?>(null)
    var sheetPkg by mutableStateOf<String?>(null)
    /** 正在选择延时冻结时间的包名 */
    var delayTarget by mutableStateOf<String?>(null)
    var delayTargetSuspend by mutableStateOf<String?>(null)
    /** 延时任务快照，供界面显示「已排定」 */
    var schedules by mutableStateOf<Map<String, Long>>(emptyMap())
        private set

    fun scheduleOf(pkg: String): Long? = schedules[pkg]

    fun refreshSchedules() {
        schedules = NextRun.all(getApplication()).associate { it.first to it.second }
    }

    fun cancelSchedule(pkg: String) {
        NextRun.remove(getApplication(), pkg)
        refreshSchedules()
        toast = L("已取消定时冻结", "Schedule cancelled")
    }

    // ---------- 批量选择（Pro） ----------
    var selectMode by mutableStateOf(false)
        private set
    var selected by mutableStateOf<Set<String>>(emptySet())
        private set

    // ---------- AppOps 隐私开关（Pro） ----------

    /** 流氓软件最常滥用的四项 */
    val privacyOps = listOf(
        "READ_CLIPBOARD" to ("读取剪贴板" to "Read clipboard"),
        "SYSTEM_ALERT_WINDOW" to ("后台弹出界面" to "Background pop-ups"),
        "GET_INSTALLED_APPS" to ("读取应用列表" to "Read app list"),
        "RUN_IN_BACKGROUND" to ("后台运行" to "Run in background"),
    )

    var opsState by mutableStateOf<Map<String, Boolean>>(emptyMap())
        private set
    var opsLoading by mutableStateOf(false)
        private set

    fun loadOps(pkg: String) {
        if (!Shell.granted()) return
        opsLoading = true
        viewModelScope.launch {
            val m = HashMap<String, Boolean>()
            for ((op, _) in privacyOps) {
                val out = Ops.appopsGet(pkg, op)
                // 输出形如 "READ_CLIPBOARD: allow; time=..." 或 "No operations."
                m[op] = !out.contains("ignore")
            }
            opsState = m
            opsLoading = false
        }
    }

    fun setOp(pkg: String, op: String, allow: Boolean) {
        if (!needShell()) return
        viewModelScope.launch {
            val r = Ops.appops(pkg, op, if (allow) "allow" else "ignore")
            if (r.ok) {
                opsState = opsState + (op to allow)
                toast = if (allow) L("已恢复允许", "Allowed again") else L("已限制", "Blocked")
            } else {
                toast = L("该机型不支持此开关（${r.code}）", "Unsupported on this device (${r.code})")
            }
        }
    }

    // ---------- 调校（Pro） ----------

    var logText by mutableStateOf<String?>(null)
        private set
    var logLoading by mutableStateOf(false)
        private set

    fun grabLogcat() {
        if (logLoading || !needShell()) return
        logLoading = true
        viewModelScope.launch {
            val r = Ops.logcat()
            logText = if (r.ok) r.output else L("抓取失败（${r.code}）\n${r.output}", "Capture failed (${r.code})\n${r.output}")
            logLoading = false
        }
    }

    fun setAnimScale(scale: String) {
        if (!needShell()) return
        viewModelScope.launch {
            var ok = 0
            for (k in listOf(
                "window_animation_scale",
                "transition_animation_scale",
                "animator_duration_scale",
            )) {
                if (Ops.setGlobal(k, scale).ok) ok++
            }
            toast = if (ok == 3) L("动画缩放已设为 ${scale}x", "Animation scale set to ${scale}x") else L("部分设置失败（$ok/3）", "Partly failed ($ok/3)")
        }
    }

    fun setStandby(pkg: String, bucket: String) {
        if (!needShell()) return
        viewModelScope.launch {
            val r = Ops.standby(pkg, bucket)
            toast = if (r.ok) L("已设为 $bucket", "Set to $bucket") else L("失败（${r.code}）", "Failed (${r.code})")
        }
    }

    /** 检查 GitHub 上的最新版本，返回 (版本号, Release 页面) */
    suspend fun checkUpdate(): Result<Pair<String, String>> = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (java.net.URL(
                "https://api.github.com/repos/1537678520/amber/releases/latest"
            ).openConnection() as java.net.HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "amber")
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val tag = Regex("\"tag_name\"\\s*:\\s*\"([^\"]+)\"").find(body)?.groupValues?.get(1)
                ?: error("no tag")
            val url = Regex("\"html_url\"\\s*:\\s*\"([^\"]+)\"").find(body)?.groupValues?.get(1)
                ?: error("no url")
            tag.removePrefix("v") to url
        }
    }

    var latestVersion by mutableStateOf<String?>(null)
        private set
    var releaseUrl by mutableStateOf<String?>(null)
        private set
    var checkingUpdate by mutableStateOf(false)
        private set

    fun checkForUpdate() {
        if (checkingUpdate) return
        checkingUpdate = true
        viewModelScope.launch {
            checkUpdate().onSuccess { (tag, url) ->
                latestVersion = tag
                releaseUrl = url
                val cur = BuildConfig.VERSION_NAME
                toast = if (tag != cur) L("发现新版本 $tag", "New version $tag")
                else L("已是最新版本", "Up to date")
            }.onFailure {
                toast = L("检查失败，稍后再试", "Check failed")
            }
            checkingUpdate = false
        }
    }

    // ---------- 运行状态 ----------

    /** 当前正在运行的包名集合 */
    var running by mutableStateOf<Set<String>>(emptySet())
        private set
    /** 当前前台应用，可能有多个（分屏 / 双开 / 画中画） */
    var foregrounds by mutableStateOf<List<String>>(emptyList())
        private set
    var refreshingRuntime by mutableStateOf(false)
        private set

    fun refreshRuntime() {
        if (refreshingRuntime || !Shell.granted()) return
        refreshingRuntime = true
        viewModelScope.launch {
            val run = Ops.runningPackages()
            val fg = Ops.foregroundPackages()
            running = run
            foregrounds = fg
            refreshingRuntime = false
        }
    }

    // ---------- 标签 ----------

    var tags by mutableStateOf<Map<String, Set<String>>>(emptyMap())
        private set
    var activeTag by mutableStateOf<String?>(null)

    fun loadTags() {
        tags = Tags.all(getApplication())
    }

    fun toggleTag(tag: String, pkg: String) {
        tags = Tags.toggle(getApplication(), tags, tag, pkg)
    }

    fun createTag(name: String) {
        tags = Tags.create(getApplication(), tags, name)
    }

    fun deleteTag(name: String) {
        tags = Tags.remove(getApplication(), tags, name)
        if (activeTag == name) activeTag = null
    }

    fun tagsOf(pkg: String): List<String> = Tags.of(tags, pkg)

    // ---------- 暂停 / 延时冻结 ----------

    fun suspendApp(e: AppEntry) {
        if (busy != null || !needShell()) return
        busy = e.pkg
        viewModelScope.launch {
            val r = Ops.suspendApp(e.pkg)
            busy = null
            if (r.ok) {
                apps = apps.map { if (it.pkg == e.pkg) it.copy(suspended = true) else it }
                toast = L("已暂停 · ${e.label}", "Suspended · ${e.label}")
            } else {
                toast = L("失败（${r.code}）", "Failed (${r.code})")
            }
        }
    }

    fun unsuspendApp(e: AppEntry) {
        if (busy != null || !needShell()) return
        busy = e.pkg
        viewModelScope.launch {
            val r = Ops.unsuspendApp(e.pkg)
            busy = null
            if (r.ok) {
                apps = apps.map { if (it.pkg == e.pkg) it.copy(suspended = false) else it }
                toast = L("已恢复 · ${e.label}", "Resumed · ${e.label}")
            } else {
                toast = L("失败（${r.code}）", "Failed (${r.code})")
            }
        }
    }

    /** 延时冻结：到点自动执行，App 退出后台也有效 */
    fun scheduleSuspend(e: AppEntry, minutes: Int) {
        val ctx = getApplication<Application>()
        NextRun.putSuspend(ctx, e.pkg, System.currentTimeMillis() + minutes * 60_000L)
        refreshSchedules()
        toast = L("$minutes 分钟后暂停 ${e.label}", "Will suspend ${e.label} in $minutes min")
    }

    fun scheduleFreeze(e: AppEntry, minutes: Int) {
        val ctx = getApplication<Application>()
        val at = System.currentTimeMillis() + minutes * 60_000L
        NextRun.put(ctx, e.pkg, at, freeze = true)
        refreshSchedules()
        toast = L("$minutes 分钟后冻结 ${e.label}", "Will freeze ${e.label} in $minutes min")
    }

    fun enterSelect() {
        selectMode = true
        selected = emptySet()
    }

    fun exitSelect() {
        selectMode = false
        selected = emptySet()
    }

    fun toggleSelect(pkg: String) {
        selected = if (pkg in selected) selected - pkg else selected + pkg
    }

    fun selectAllVisible() {
        selected = visible.map { it.pkg }.toSet()
    }

    /**
     * 批量冻结 / 解冻。系统关键组件会被跳过并计入失败。
     */
    fun batchApply(freeze: Boolean) {
        if (busy != null || !needShell()) return
        val pkgs = selected.toList()
        if (pkgs.isEmpty()) {
            toast = L("先选几个应用", "Select some apps first")
            return
        }
        busy = "__batch__"
        viewModelScope.launch {
            var ok = 0
            var skipped = 0
            for (p in pkgs) {
                val e = apps.firstOrNull { it.pkg == p } ?: continue
                if (freeze && isCritical(e)) {
                    skipped++
                    continue
                }
                if (e.enabled == !freeze) {
                    ok++
                    continue
                }
                val r = if (freeze) Ops.freeze(p) else Ops.unfreeze(p)
                if (r.ok) {
                    ok++
                    apps = apps.map { if (it.pkg == p) it.copy(enabled = !freeze) else it }
                }
            }
            busy = null
            toast = buildString {
                append(if (freeze) L("已冻结 $ok 个", "Frozen $ok") else L("已解冻 $ok 个", "Unfrozen $ok"))
                if (skipped > 0) append(L("，跳过 $skipped 个关键组件", ", skipped $skipped critical"))
            }
            exitSelect()
        }
    }
    var showGuide by mutableStateOf(false)
    /** 升级 / 激活界面 */
    var showActivation by mutableStateOf(false)
    /** 关于 / 更新日志 */
    var showAbout by mutableStateOf(false)
    /** 共存安装 */

    /** 包被重新签名过（二次打包），此时拒绝一切特权操作 */
    var tampered by mutableStateOf(false)
        private set

    // ---------- 卡密（仅 pro 版启用） ----------

    var licensed by mutableStateOf(false)
        private set
    var activating by mutableStateOf(false)
        private set
    var licenseMsg by mutableStateOf<String?>(null)

    val deviceCode: String by lazy {
        License.deviceCode(getApplication(), repo.signatureDigest())
    }

    init {
        refreshShizuku()
        reload()
        checkTamper()
        loadTags()
        refreshSchedules()
        licensed = License.isActive(getApplication())
        verifyLicenseWithServer()
    }

    /**
     * 服务端复核授权。
     * 本地布尔值只是"上次已知状态"，真正的判定交给服务器；
     * 断网时保留本地状态，不影响离线使用。
     */
    fun verifyLicenseWithServer() {
        val app = getApplication<Application>()
        val key = License.savedKey(app)
        if (key.isEmpty()) return
        viewModelScope.launch {
            val r = runCatching {
                val s = ThomeClient.establish(app, deviceCode)
                ThomeClient.check(app, s, key).getOrThrow()
            }
            r.onSuccess { c ->
                if (c.valid) {
                    licensed = true
                } else {
                    License.clear(app)
                    licensed = false
                    licenseMsg = L("授权已失效（${c.status}），请重新激活", "License invalid (${c.status}), please reactivate")
                }
            }
        }
    }

    fun activateLicense(key: String) {
        if (activating) return
        if (key.isBlank()) {
            licenseMsg = L("请输入卡密", "Enter your license key")
            return
        }
        activating = true
        licenseMsg = null
        viewModelScope.launch {
            val app = getApplication<Application>()
            val device = deviceCode
            val result = runCatching {
                val session = ThomeClient.establish(app, device)
                ThomeClient.activate(app, session, key.trim()).getOrThrow()
            }
            activating = false
            result.onSuccess { exp ->
                License.save(app, key.trim(), exp)
                licensed = true
                showActivation = false
                toast = L("授权成功", "Activated")
            }.onFailure { e ->
                licenseMsg = e.message ?: L("激活失败", "Activation failed")
            }
        }
    }

    fun checkTamper() {
        val sig = repo.signatureDigest()
        // 取不到签名（长度不对）时不误判，交给正常流程
        tampered = sig.length == 64 && !Guard.verified(sig)
    }

    // ---------- 派生数据 ----------

    val visible: List<AppEntry>
        get() {
            val q = query.trim().lowercase()
            return apps.filter { e ->
                val scheduled = schedules[e.pkg]
                val pass = when (filter) {
                    AppFilter.All -> true
                    AppFilter.Frozen -> !e.enabled
                    AppFilter.PendingFreeze -> scheduled != null && modeOf(e.pkg) == NextRun.MODE_FREEZE
                    AppFilter.Suspended -> e.suspended
                    AppFilter.PendingSuspend -> scheduled != null && modeOf(e.pkg) == NextRun.MODE_SUSPEND
                    AppFilter.User -> !e.system
                    AppFilter.System -> e.system
                }
                val tagPass = activeTag?.let { e.pkg in (tags[it] ?: emptySet()) } ?: true
                pass && tagPass && (q.isEmpty() || e.label.lowercase().contains(q) || e.pkg.contains(q))
            }
        }

    val frozenCount: Int get() = apps.count { !it.enabled || it.suspended }
    val systemCount: Int get() = apps.count { it.system }
    val userCount: Int get() = apps.count { !it.system }
    val dangerCount: Int get() = perms.sumOf { it.grantedCount }

    /** 发布版没有卡密，功能全开；测试版由 licensed 决定 */
    val proUnlocked: Boolean get() = !BuildConfig.LICENSE_ENABLED || licensed

    fun icon(pkg: String) = repo.icon(pkg)
    fun signature() = repo.signatureDigest()

    fun entry(pkg: String?): AppEntry? = pkg?.let { p -> apps.firstOrNull { it.pkg == p } }

    /**
     * 冻结这些包会让手机直接不可用：系统 UI、桌面、电话、设置、以及琥珀自己。
     * 宁可少一个功能，也不能让用户把手机刷成砖。
     */
    private val criticalPkgs = setOf(
        "android",
        "com.android.systemui",
        "com.android.settings",
        "com.android.phone",
        "com.android.server.telecom",
        "com.android.providers.settings",
        "com.android.providers.telephony",
        "com.android.permissioncontroller",
        "com.google.android.permissioncontroller",
    )

    fun modeOf(pkg: String): Int = NextRun.modeOf(getApplication(), pkg)

    fun isCritical(e: AppEntry): Boolean =
        e.pkg in criticalPkgs ||
            e.pkg == getApplication<Application>().packageName ||
            repo.isDefaultLauncher(e.pkg)

    // ---------- Shizuku ----------

    fun refreshShizuku() {
        ready = Shell.ready()
        granted = Shell.granted()
        version = Shell.version()
        uid = Shell.uid()
    }

    fun requestShizuku() {
        Shell.requestPermission(0)
    }

    fun onShizukuChanged() {
        refreshShizuku()
        if (ready && !granted) requestShizuku()
    }

    fun onPermissionResult(ok: Boolean) {
        refreshShizuku()
        toast = if (ok) L("Shizuku 授权成功", "Shizuku granted") else L("授权被拒绝", "Permission denied")
    }

    // ---------- 数据加载 ----------

    fun reload() {
        loading = true
        viewModelScope.launch {
            val list = withContext(Dispatchers.IO) { repo.load() }
            apps = list
            loading = false
        }
    }

    fun scanPerms() {
        if (scanning) return
        scanning = true
        viewModelScope.launch {
            val source = apps
            val out = withContext(Dispatchers.IO) {
                source.mapNotNull { e ->
                    val rows = repo.dangerousGranted(e.pkg)
                    if (rows.any { it.granted }) PermApp(e.pkg, e.label, rows) else null
                }
            }
            perms = out.sortedWith(compareByDescending<PermApp> { it.grantedCount }.thenBy { it.label })
            scanning = false
        }
    }

    // ---------- 操作 ----------

    private fun needShell(): Boolean {
        if (tampered) {
            toast = L("签名校验失败，已停止特权操作", "Signature check failed")
            return false
        }
        if (!Shell.granted()) {
            toast = L("先给琥珀 Shizuku 授权", "Grant Shizuku permission first")
            refreshShizuku()
            return false
        }
        return true
    }

    fun toggleFreeze(e: AppEntry) {
        if (busy != null || !needShell()) return
        if (!e.enabled && isCritical(e)) {
            toast = L("${e.label} 是系统关键组件，已阻止冻结", "${e.label} is a critical component, frozen refused")
            return
        }
        busy = e.pkg
        viewModelScope.launch {
            val willEnable = !e.enabled
            val r: CmdResult = if (willEnable) Ops.unfreeze(e.pkg) else Ops.freeze(e.pkg)
            busy = null
            if (r.ok) {
                apps = apps.map { if (it.pkg == e.pkg) it.copy(enabled = willEnable) else it }
                toast = if (willEnable) L("已解冻 · ${e.label}", "Unfrozen · ${e.label}")
                    else L("已冻结 · ${e.label}", "Frozen · ${e.label}")
            } else {
                toast = L("失败（${r.code}）· ", "Failed (${r.code}) · ") +
                    (r.output.lineSequence().firstOrNull() ?: "").take(60)
            }
        }
    }

    fun forceStop(e: AppEntry) {
        if (busy != null || !needShell()) return
        busy = e.pkg
        viewModelScope.launch {
            val r = Ops.forceStop(e.pkg)
            busy = null
            toast = if (r.ok) L("已停止 · ${e.label}", "Stopped · ${e.label}") else L("失败（${r.code}）", "Failed (${r.code})")
        }
    }

    fun restrictBackground(e: AppEntry) {
        if (busy != null || !needShell()) return
        busy = e.pkg
        viewModelScope.launch {
            val r = Ops.appops(e.pkg, "RUN_IN_BACKGROUND", "ignore")
            busy = null
            toast = if (r.ok) L("已禁止后台运行 · ${e.label}", "Background blocked · ${e.label}") else L("失败（${r.code}）", "Failed (${r.code})")
        }
    }

    fun revokeAll(e: AppEntry) {
        if (busy != null || !needShell()) return
        busy = e.pkg
        viewModelScope.launch {
            val rows = withContext(Dispatchers.IO) { repo.dangerousGranted(e.pkg) }.filter { it.granted }
            var okCount = 0
            for (row in rows) {
                if (Ops.revoke(e.pkg, row.perm).ok) okCount++
            }
            busy = null
            toast = L("撤销 $okCount/${rows.size} 项权限", "Revoked $okCount/${rows.size}")
            scanPerms()
        }
    }

    fun revokeOne(permApp: PermApp, perm: String) {
        if (busy != null || !needShell()) return
        busy = permApp.pkg
        viewModelScope.launch {
            val r = Ops.revoke(permApp.pkg, perm)
            busy = null
            if (r.ok) {
                perms = perms.map { p ->
                    if (p.pkg != permApp.pkg) p
                    else p.copy(rows = p.rows.map { if (it.perm == perm) it.copy(granted = false) else it })
                }.filter { it.grantedCount > 0 }
                toast = L("已撤销 ${perm.substringAfterLast('.')}", "Revoked ${perm.substringAfterLast('.')}")
            } else {
                toast = L("该权限无法由 shell 撤销", "This permission cannot be revoked by shell")
            }
        }
    }

    fun clearData(e: AppEntry) {
        if (busy != null || !needShell()) return
        busy = e.pkg
        viewModelScope.launch {
            val r = Ops.clearData(e.pkg)
            busy = null
            toast = if (r.ok) L("已清除数据 · ${e.label}", "Data cleared · ${e.label}") else L("失败（${r.code}）", "Failed (${r.code})")
        }
    }

    fun killAll() {
        if (busy != null || !needShell()) return
        busy = "__all__"
        viewModelScope.launch {
            val r = Ops.killBackground()
            busy = null
            toast = if (r.ok) L("已回收后台进程", "Background cleared") else L("失败（${r.code}）", "Failed (${r.code})")
        }
    }

    fun trimCaches() {
        if (busy != null || !needShell()) return
        busy = "__all__"
        viewModelScope.launch {
            val r = Ops.trimCaches()
            busy = null
            toast = if (r.ok) L("已丢弃应用缓存", "Caches trimmed") else L("失败（${r.code}）", "Failed (${r.code})")
        }
    }

    fun copy(text: String) {
        val cm = getApplication<Application>().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("amber", text))
        toast = L("已复制到剪贴板", "Copied")
    }

    fun selectGroup(g: AppGroup) {
        group = g
        sub = null
    }

    fun go(target: Tab, preset: AppFilter? = null) {
        if (preset != null) {
            group = when (preset) {
                AppFilter.Frozen, AppFilter.PendingFreeze -> AppGroup.Freeze
                AppFilter.Suspended, AppFilter.PendingSuspend -> AppGroup.Suspend
                AppFilter.User -> AppGroup.User
                AppFilter.System -> AppGroup.System
                AppFilter.All -> AppGroup.All
            }
            sub = preset
        }
        tab = target
    }
}
