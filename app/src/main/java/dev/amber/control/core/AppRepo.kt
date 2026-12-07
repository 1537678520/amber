package dev.amber.control.core

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.PermissionInfo
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap

data class AppEntry(
    val pkg: String,
    val label: String,
    val system: Boolean,
    val enabled: Boolean,
    val suspended: Boolean,
    val uid: Int,
)

data class PermRow(
    val perm: String,
    val granted: Boolean,
) {
    val short: String get() = perm.substringAfterLast('.')
}

data class PermApp(
    val pkg: String,
    val label: String,
    val rows: List<PermRow>,
) {
    val grantedCount: Int get() = rows.count { it.granted }
}

/**
 * 用本进程的 PackageManager 做只读查询（不需要任何特权），
 * 只有"改状态"才走 Shizuku。
 */
class AppRepo(private val ctx: Context) {

    private val pm: PackageManager = ctx.packageManager
    private val icons = HashMap<String, ImageBitmap>()

    fun load(): List<AppEntry> {
        val out = ArrayList<AppEntry>(256)
        val installed = runCatching {
            pm.getInstalledApplications(PackageManager.GET_META_DATA)
        }.getOrDefault(emptyList())

        for (ai in installed) {
            val label = runCatching { ai.loadLabel(pm).toString() }.getOrDefault(ai.packageName)
            out += AppEntry(
                pkg = ai.packageName,
                label = label,
                system = (ai.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
                enabled = ai.enabled,
                suspended = (ai.flags and ApplicationInfo.FLAG_SUSPENDED) != 0,
                uid = ai.uid,
            )
        }
        return out.sortedWith(compareBy({ it.system }, { it.label.lowercase() }))
    }

    fun icon(pkg: String): ImageBitmap? {
        icons[pkg]?.let { return it }
        return runCatching {
            val d = pm.getApplicationIcon(pkg)
            d.toBitmap(width = 108, height = 108).asImageBitmap()
        }.onSuccess { icons[pkg] = it }.getOrNull()
    }

    /** 某个应用"已授予的危险权限"清单 */
    fun dangerousGranted(pkg: String): List<PermRow> {
        val pi = runCatching {
            pm.getPackageInfo(pkg, PackageManager.GET_PERMISSIONS)
        }.getOrNull() ?: return emptyList()

        val reqs = pi.requestedPermissions ?: return emptyList()
        val flags = pi.requestedPermissionsFlags ?: IntArray(0)
        val out = ArrayList<PermRow>()

        reqs.forEachIndexed { i, p ->
            val info = runCatching { pm.getPermissionInfo(p, 0) }.getOrNull() ?: return@forEachIndexed
            val base = info.protectionLevel and PermissionInfo.PROTECTION_MASK_BASE
            if (base != PermissionInfo.PROTECTION_DANGEROUS) return@forEachIndexed
            val granted = (flags.getOrElse(i) { 0 } and android.content.pm.PackageInfo.REQUESTED_PERMISSION_GRANTED) != 0
            out += PermRow(p, granted)
        }
        return out
    }

    /** 当前默认桌面：冻结它会让手机无法回到主屏，必须拦住 */
    fun isDefaultLauncher(pkg: String): Boolean {
        return runCatching {
            val intent = android.content.Intent(android.content.Intent.ACTION_MAIN)
                .addCategory(android.content.Intent.CATEGORY_HOME)
            val r = pm.resolveActivity(intent, android.content.pm.PackageManager.MATCH_DEFAULT_ONLY)
            r?.activityInfo?.packageName == pkg
        }.getOrDefault(false)
    }

    /** 签名证书的 SHA-256（完整 64 位），原生侧用它判断包是否被重新签名 */
    fun signatureDigest(): String {
        return runCatching {
            val sigs = pm.getPackageInfo(
                ctx.packageName,
                PackageManager.GET_SIGNATURES
            ).signatures ?: return "unknown"
            val md = java.security.MessageDigest.getInstance("SHA-256")
            sigs.forEach { md.update(it.toByteArray()) }
            md.digest().joinToString("") { "%02x".format(it) }
        }.getOrDefault("unknown")
    }
}
