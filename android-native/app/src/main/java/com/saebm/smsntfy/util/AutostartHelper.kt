package com.saebm.smsntfy.util

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log

/**
 * Opens the vendor autostart screen for this app.
 *
 * The screen is resolved by trying each known component until one accepts the
 * launch: Android 11+ package-visibility rules make
 * [android.content.pm.PackageManager.resolveActivity] unreliable for vendor
 * packages, while a direct launch fails cleanly with
 * [android.content.ActivityNotFoundException].
 */
object AutostartHelper {

    private const val TAG = "AutostartHelper"

    /** Returns true when a vendor autostart screen or the app-details page opened. */
    fun openAutostartSettings(context: Context): Boolean {
        val targets = AutostartPolicy.autostartTargets(Build.MANUFACTURER, Build.BRAND)
        for (target in targets) {
            val intent = Intent().apply {
                component = ComponentName(target.packageName, target.className)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(intent)
                Log.d(TAG, "Opened autostart screen ${target.component}")
                return true
            } catch (error: Exception) {
                Log.d(TAG, "Autostart screen ${target.component} unavailable: ${error.javaClass.simpleName}")
            }
        }
        return openAppDetails(context)
    }

    /** Fallback: the app's own system page, where background/autostart entries live. */
    fun openAppDetails(context: Context): Boolean {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            true
        } catch (error: Exception) {
            Log.w(TAG, "App details screen unavailable", error)
            false
        }
    }
}
