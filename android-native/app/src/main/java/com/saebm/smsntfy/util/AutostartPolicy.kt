package com.saebm.smsntfy.util

/**
 * Framework-free rules for OEM autostart screens.
 *
 * Aggressive OEM skins (MIUI/HyperOS, EMUI, ColorOS, Funtouch, One UI) run their
 * own app killer on top of Android's Doze. Exempting the app from battery
 * optimization only satisfies AOSP; the vendor permission must be granted by the
 * user from a vendor settings screen, so the app can only deep-link to it.
 */
object AutostartPolicy {

    /** A settings screen identified by "package/class". */
    data class AutostartTarget(val packageName: String, val className: String) {
        val component: String get() = "$packageName/$className"
    }

    private val miuiTargets = listOf(
        AutostartTarget(
            "com.miui.securitycenter",
            "com.miui.permcenter.autostart.AutoStartManagementActivity"
        ),
        AutostartTarget(
            "com.miui.securitycenter",
            "com.miui.permcenter.autostart.AutoStartDetailManagementActivity"
        )
    )

    private val huaweiTargets = listOf(
        AutostartTarget(
            "com.huawei.systemmanager",
            "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"
        ),
        AutostartTarget(
            "com.huawei.systemmanager",
            "com.huawei.systemmanager.optimize.process.ProtectActivity"
        )
    )

    private val colorOsTargets = listOf(
        AutostartTarget(
            "com.coloros.safecenter",
            "com.coloros.safecenter.permission.startup.StartupAppListActivity"
        ),
        AutostartTarget(
            "com.coloros.safecenter",
            "com.coloros.safecenter.startupapp.StartupAppListActivity"
        ),
        AutostartTarget(
            "com.oplus.safecenter",
            "com.oplus.safecenter.startupapp.StartupAppListActivity"
        )
    )

    private val vivoTargets = listOf(
        AutostartTarget(
            "com.vivo.permissionmanager",
            "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"
        ),
        AutostartTarget(
            "com.iqoo.secure",
            "com.iqoo.secure.ui.phoneoptimize.BgStartUpManager"
        )
    )

    private val samsungTargets = listOf(
        AutostartTarget(
            "com.samsung.android.lool",
            "com.samsung.android.sm.ui.battery.BatteryActivity"
        ),
        AutostartTarget(
            "com.samsung.android.sm",
            "com.samsung.android.sm.ui.battery.BatteryActivity"
        )
    )

    /** Normalizes a Build.MANUFACTURER/Build.BRAND pair into a vendor family. */
    fun vendorFamily(manufacturer: String, brand: String): String {
        val identity = "${manufacturer.lowercase()} ${brand.lowercase()}"
        return when {
            listOf("xiaomi", "redmi", "poco").any { identity.contains(it) } -> "xiaomi"
            listOf("huawei", "honor").any { identity.contains(it) } -> "huawei"
            listOf("oppo", "realme", "oneplus", "oplus").any { identity.contains(it) } -> "coloros"
            listOf("vivo", "iqoo").any { identity.contains(it) } -> "vivo"
            "samsung" in identity -> "samsung"
            else -> "aosp"
        }
    }

    /** Candidate settings screens, most specific first. Empty for plain AOSP. */
    fun autostartTargets(manufacturer: String, brand: String): List<AutostartTarget> =
        when (vendorFamily(manufacturer, brand)) {
            "xiaomi" -> miuiTargets
            "huawei" -> huaweiTargets
            "coloros" -> colorOsTargets
            "vivo" -> vivoTargets
            "samsung" -> samsungTargets
            else -> emptyList()
        }

    /**
     * True when the vendor runs its own killer, so battery exemption alone cannot
     * keep the service alive and the user must grant autostart manually.
     */
    fun requiresManualAutostart(manufacturer: String, brand: String): Boolean =
        autostartTargets(manufacturer, brand).isNotEmpty()
}
