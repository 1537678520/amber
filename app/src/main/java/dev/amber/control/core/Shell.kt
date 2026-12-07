package dev.amber.control.core

import android.content.pm.PackageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku
import rikka.shizuku.ShizukuRemoteProcess
import java.util.concurrent.TimeUnit

data class CmdResult(val cmd: String, val code: Int, val output: String) {
    val ok: Boolean get() = code == 0
}

/**
 * 所有特权操作的唯一出口。
 * 命令一律通过 Shizuku 以 shell(uid 2000) 身份执行，本进程自身不申请任何系统权限。
 */
object Shell {

    private val TOKEN = Regex("^[A-Za-z0-9_.:\\-]+$")

    /**
     * 由 App 注入的轻量完整性探针。
     * 不放在启动时一次性判断——那样只要定位到入口就能绕过；
     * 这里每隔若干次命令随机抽检一次，失败时静默降级，
     * 让改动者拿到的只是"这条命令莫名失败"，而不是一个明确的告警页。
     */
    var integrityProbe: (() -> Boolean)? = null

    private var calls = 0L

    fun valid(token: String): Boolean = TOKEN.matches(token)

    fun ready(): Boolean = runCatching { Shizuku.pingBinder() }.getOrDefault(false)

    fun granted(): Boolean = runCatching {
        ready() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    }.getOrDefault(false)

    fun version(): Int = runCatching { Shizuku.getVersion() }.getOrDefault(0)

    fun uid(): Int = runCatching { Shizuku.getUid() }.getOrDefault(-1)

    fun requestPermission(code: Int) {
        runCatching { Shizuku.requestPermission(code) }
    }

    /**
     * Shizuku 13.x 把 newProcess 收成了 private，但 shell 通道仍是最省事的执行方式，
     * 这里通过反射拿到它（rikka.shizuku.** 已经在 proguard 里整体保留）。
     */
    private val newProcessMethod: java.lang.reflect.Method? by lazy {
        runCatching {
            Class.forName("rikka.shizuku.Shizuku")
                .getDeclaredMethod(
                    "newProcess",
                    Array<String>::class.java,
                    Array<String>::class.java,
                    String::class.java,
                )
                .apply { isAccessible = true }
        }.getOrNull()
    }

    private fun spawn(cmd: String): Process {
        val m = newProcessMethod ?: error("Shizuku.newProcess 不可用，请升级 Shizuku")
        return m.invoke(null, arrayOf("sh", "-c", "$cmd 2>&1"), null, null) as Process
    }

    /**
     * 执行一条 shell 命令。stdout/stderr 合并，带超时与强制回收。
     */
    suspend fun run(cmd: String, timeoutMs: Long = 20_000L): CmdResult = withContext(Dispatchers.IO) {
        // 抽样校验：每 7 次命令查一次，分散且不可预期位置
        calls++
        if (calls % 7 == 0L) {
            val ok = runCatching { integrityProbe?.invoke() ?: true }.getOrDefault(true)
            if (!ok) {
                // 延迟降级：不给明确原因，不让对方知道踩到了校验点
                return@withContext CmdResult(cmd, 1, "")
            }
        }

        val t0 = System.currentTimeMillis()
        val buf = StringBuilder()
        var code = -1

        try {
            val p = spawn(cmd)
            runCatching { p.outputStream.close() }

            val reader = Thread {
                runCatching {
                    p.inputStream.bufferedReader().forEachLine { buf.append(it).append('\n') }
                }
            }.apply {
                isDaemon = true
                start()
            }

            if (p is ShizukuRemoteProcess) {
                // ShizukuRemoteProcess 重写了 waitFor()，但没实现带超时的版本：
                // 走 Process 默认实现会在进程还活着时把 exitValue() 的
                // "process hasn't exited" 抛出来。必须用它自己的 waitForTimeout。
                val finished = p.waitForTimeout(timeoutMs, TimeUnit.MILLISECONDS)
                if (finished) {
                    reader.join(800L)
                    code = runCatching { p.exitValue() }.getOrDefault(-1)
                } else {
                    p.destroyForcibly()
                    reader.join(400L)
                    code = -2
                    buf.append("[超时 ${timeoutMs}ms]")
                }
            } else if (p.waitFor(timeoutMs, TimeUnit.MILLISECONDS)) {
                reader.join(800L)
                code = runCatching { p.exitValue() }.getOrDefault(-1)
            } else {
                p.destroyForcibly()
                reader.join(400L)
                code = -2
                buf.append("[超时 ${timeoutMs}ms]")
            }
        } catch (t: Throwable) {
            code = -3
            buf.append(t.message ?: t.javaClass.simpleName)
        }

        CmdResult(cmd, code, buf.toString().trimEnd())
            .also { OpLog.record(it, System.currentTimeMillis() - t0) }
    }
}
