package com.saebm.smsntfy.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.saebm.smsntfy.receiver.WatchdogReceiver

/**
 * Re-arms the forwarding service with a periodic inexact alarm.
 *
 * The alarm survives process death and vendor task cleaners, and
 * [AlarmManager.setAndAllowWhileIdle] still fires while the device is idle.
 * Scheduling only happens while the user keeps the service enabled, so a
 * deliberately stopped service is never resurrected.
 */
object ServiceWatchdog {

    private const val TAG = "ServiceWatchdog"
    private const val REQUEST_CODE = 7301

    fun schedule(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        if (alarmManager == null) {
            Log.w(TAG, "AlarmManager unavailable; watchdog not scheduled")
            return
        }
        val triggerAt = WatchdogPolicy.nextTriggerAt(System.currentTimeMillis())
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    pendingIntent(context)
                )
            } else {
                alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent(context))
            }
            Log.d(TAG, "Watchdog armed for +${WatchdogPolicy.INTERVAL_MS} ms")
        } catch (error: Exception) {
            Log.w(TAG, "Failed to arm watchdog", error)
        }
    }

    fun cancel(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        val intent = pendingIntent(context)
        try {
            alarmManager?.cancel(intent)
        } catch (error: Exception) {
            Log.w(TAG, "Failed to cancel watchdog", error)
        } finally {
            intent.cancel()
        }
    }

    private fun pendingIntent(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            Intent(context, WatchdogReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
}
