package dev.amber.control.core

import android.content.Context

/**
 * 面向业务的命令封装。
 *
 * 两条硬约束：
 *  1. 命令串一律由 [Guard] 的原生 VM 生成，Kotlin 侧不出现任何 shell 明文；
 *  2. 外部传入的包名 / 权限名先做白名单校验，杜绝命令拼接注入。
 */
object Ops {

    private fun denied(what: String) = CmdResult(what, -10, "参数非法，已拦截")
    private fun noNative(what: String) = CmdResult(what, -11, "原生加固模块未加载，拒绝下发命令")

    /** 冻结：disable-user，应用图标变灰、不可启动 */
    suspend fun freeze(pkg: String): CmdResult {
        if (!Shell.valid(pkg)) return denied("freeze")
        val cmd = Guard.freezeCmd(pkg) ?: return noNative("freeze")
        return Shell.run(cmd)
    }

    /** 解冻 */
    suspend fun unfreeze(pkg: String): CmdResult {
        if (!Shell.valid(pkg)) return denied("unfreeze")
        val cmd = Guard.enableCmd(pkg) ?: return noNative("unfreeze")
        return Shell.run(cmd)
    }

    suspend fun forceStop(pkg: String): CmdResult {
        if (!Shell.valid(pkg)) return denied("stop")
        val stop = Guard.stopCmd(pkg) ?: return noNative("stop")
        return Shell.run(stop)
    }

    /** 回收全部后台进程 */
    suspend fun killBackground(): CmdResult {
        val cmd = Guard.killCmd() ?: return noNative("killall")
        return Shell.run(cmd)
    }

    /** 丢弃应用缓存 */
    suspend fun trimCaches(): CmdResult {
        val cmd = Guard.trimCmd() ?: return noNative("trim")
        return Shell.run(cmd)
    }

    /** 撤销运行时权限 */
    suspend fun revoke(pkg: String, perm: String): CmdResult {
        if (!Shell.valid(pkg) || !Shell.valid(perm)) return denied("revoke")
        val cmd = Guard.revokeCmd(pkg, perm) ?: return noNative("revoke")
        return Shell.run(cmd)
    }

    /** AppOps 开关，例如 RUN_IN_BACKGROUND=ignore 关闭后台运行 */
    suspend fun appops(pkg: String, op: String, mode: String): CmdResult {
        if (!Shell.valid(pkg) || !Shell.valid(op) || !Shell.valid(mode)) return denied("appops")
        val cmd = Guard.appopsCmd(pkg, op, mode) ?: return noNative("appops")
        return Shell.run(cmd)
    }

    /** 挂起：应用保留数据，但系统层面视为不可用 */
    suspend fun suspendApp(pkg: String): CmdResult {
        if (!Shell.valid(pkg)) return denied("suspend")
        val cmd = Guard.suspendCmd(pkg) ?: return noNative("suspend")
        return Shell.run(cmd)
    }

    suspend fun unsuspendApp(pkg: String): CmdResult {
        if (!Shell.valid(pkg)) return denied("unsuspend")
        val cmd = Guard.unsuspendCmd(pkg) ?: return noNative("unsuspend")
        return Shell.run(cmd)
    }

    /** 当前所有进程的包名（用于判断是否正在运行） */
    suspend fun runningPackages(): Set<String> {
        val cmd = Guard.psCmd() ?: return emptySet()
        val out = Shell.run(cmd, 20_000).output
        return out.lineSequence()
            .map { it.trim() }
            .filter { it.contains('.') && !it.startsWith("PID") }
            .map { it.substringBefore(':') }
            .filter { Shell.valid(it) }
            .toSet()
    }

    /** 当前前台应用的包名，取不到返回 null */
    /**
     * 当前处于前台的应用，可能有多个（分屏、双开、画中画）。
     * 用 dumpsys activity 里的 topResumedActivity + mResumedActivity 一起取，
     * 比只看一个字段更全。
     */
    suspend fun foregroundPackages(): List<String> {
        val cmd = Guard.topActivityCmd() ?: return emptyList()
        val out = Shell.run(cmd, 15_000).output
        val pkgRe = Regex("([a-zA-Z][a-zA-Z0-9_.]+)/[a-zA-Z0-9_.]+")
        return out.lineSequence()
            .filter { it.contains("ResumedActivity") }
            .flatMap { line -> pkgRe.findAll(line).map { it.groupValues[1] } }
            .filter { Shell.valid(it) }
            .distinct()
            .toList()
    }

    /** 到点的延时任务；没有需要执行的返回时也返回 0 表示无操作 */
    suspend fun runDueSchedules(ctx: Context): Int {
        val now = System.currentTimeMillis()
        var n = 0
        for ((pkg, at, freeze) in NextRun.all(ctx)) {
            if (at > now) continue
            val mode = NextRun.modeOf(ctx, pkg)
            val ok = if (mode == NextRun.MODE_SUSPEND) suspendApp(pkg).ok
            else if (freeze) freeze(pkg).ok else unfreeze(pkg).ok
            if (ok) n++
            NextRun.remove(ctx, pkg)
        }
        return n
    }

    /** 读取某个 AppOps 的当前状态，返回原始输出 */
    suspend fun appopsGet(pkg: String, op: String): String {
        if (!Shell.valid(pkg) || !Shell.valid(op)) return ""
        val cmd = Guard.appopsGetCmd(pkg, op) ?: return ""
        return Shell.run(cmd).output
    }

    /** 抓取最近日志 */
    suspend fun logcat(): CmdResult {
        val cmd = Guard.logcatCmd() ?: return noNative("logcat")
        return Shell.run(cmd, 20_000)
    }

    /** 修改全局设置，例如动画缩放 */
    suspend fun setGlobal(key: String, value: String): CmdResult {
        if (!Shell.valid(key) || !Shell.valid(value)) return denied("settings")
        val cmd = Guard.settingCmd(key, value) ?: return noNative("settings")
        return Shell.run(cmd)
    }

    /** 调整应用的待机分组：active / working_set / frequent / rare / restricted */
    suspend fun standby(pkg: String, bucket: String): CmdResult {
        if (!Shell.valid(pkg) || !Shell.valid(bucket)) return denied("standby")
        val cmd = Guard.standbyCmd(pkg, bucket) ?: return noNative("standby")
        return Shell.run(cmd)
    }

    /** 清除应用数据（危险操作，UI 侧二次确认） */
    suspend fun clearData(pkg: String): CmdResult {
        if (!Shell.valid(pkg)) return denied("clear")
        val cmd = Guard.clearCmd(pkg) ?: return noNative("clear")
        return Shell.run(cmd)
    }
}
