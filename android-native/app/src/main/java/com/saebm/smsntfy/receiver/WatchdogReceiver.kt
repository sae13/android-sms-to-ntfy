package com.saebm.smsntfy.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.saebm.smsntfy.SmsNtfyApplication
import com.saebm.smsntfy.service.ServicePresence
import com.saebm.smsntfy.service.ServiceWatchdog
import com.saebm.smsntfy.service.SmsForwardingService
import com.saebm.smsntfy.service.WatchdogPolicy

/**
 * Periodic watchdog alarm: revives the forwarding service after a vendor or
 * low-memory kill, then re-arms itself.
 */
class WatchdogReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "WatchdogReceiver"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as? SmsNtfyApplication
        if (app == null) {
            Log.w(TAG, "Application context unavailable; watchdog skipped")
            return
        }

        val shouldRevive = WatchdogPolicy.shouldRevive(
            isPersistent = app.preferences.isServiceRunning,
            isServiceRunning = ServicePresence.isRunning
        )
        Log.d(TAG, "Watchdog fired: revive=$shouldRevive")

        if (shouldRevive) {
            val serviceIntent = Intent(context, SmsForwardingService::class.java).apply {
                action = SmsForwardingService.ACTION_START_SERVICE
            }
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(serviceIntent)
                } else {
                    context.startService(serviceIntent)
                }
            } catch (error: Exception) {
                // Android 12+ refuses background foreground-service starts unless the
                // app is exempt from battery optimization; keep the alarm armed so a
                // later attempt succeeds once the exemption is granted.
                Log.w(TAG, "Watchdog could not restart the service", error)
            }
        }

        if (app.preferences.isServiceRunning) {
            ServiceWatchdog.schedule(context)
        }
    }
}
