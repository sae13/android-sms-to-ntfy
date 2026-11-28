package com.saebm.smsntfy.service

/**
 * Framework-free watchdog rules.
 *
 * Vendor skins and low-memory killers can terminate the forwarding service even
 * when it is a foreground service. A periodic alarm re-arms it; the alarm only
 * revives a service the user asked to keep running, never a stopped one.
 */
object WatchdogPolicy {

    /** 15 minutes: the shortest interval Doze buckets allow for setAndAllowWhileIdle. */
    const val INTERVAL_MS = 15 * 60 * 1000L

    fun nextTriggerAt(nowMs: Long): Long = nowMs + INTERVAL_MS

    fun shouldRevive(isPersistent: Boolean, isServiceRunning: Boolean): Boolean =
        isPersistent && !isServiceRunning
}
