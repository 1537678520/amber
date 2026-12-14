package dev.amber.control

import android.app.Application
import android.content.pm.PackageManager
import dev.amber.control.core.Guard
import dev.amber.control.core.Shell
import java.security.MessageDigest

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        instance = this
        dev.amber.control.i18n.Locale_.load(this)
        installIntegrityProbe()
    }

    /** 让 Shell 在运行中随机抽检包体签名，失败则静默降级 */
    private fun installIntegrityProbe() {
        val ctx = this
        Shell.integrityProbe = {
            val sig = runCatching {
                val sigs = ctx.packageManager
                    .getPackageInfo(ctx.packageName, PackageManager.GET_SIGNATURES)
                    .signatures ?: return@runCatching ""
                val md = MessageDigest.getInstance("SHA-256")
                sigs.forEach { md.update(it.toByteArray()) }
                md.digest().joinToString("") { "%02x".format(it) }
            }.getOrDefault("")
            sig.length == 64 && Guard.verified(sig)
        }
    }

    companion object {
        lateinit var instance: App
            private set
    }
}
