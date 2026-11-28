package com.saebm.smsntfy.service

/**
 * In-process presence flag for [SmsForwardingService].
 *
 * A receiver running in the same process can only observe the service through
 * shared memory; when the vendor killer terminates the process the flag is
 * false again, which is exactly the signal the watchdog needs.
 */
object ServicePresence {

    @Volatile
    var isRunning: Boolean = false
        private set

    fun markRunning() {
        isRunning = true
    }

    fun markStopped() {
        isRunning = false
    }
}
