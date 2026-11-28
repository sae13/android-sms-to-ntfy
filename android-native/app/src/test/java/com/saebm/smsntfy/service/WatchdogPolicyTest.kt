package com.saebm.smsntfy.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WatchdogPolicyTest {

    @Test
    fun watchdogRevivesOnlyAPersistentServiceThatIsNotRunning() {
        assertTrue(WatchdogPolicy.shouldRevive(isPersistent = true, isServiceRunning = false))
        assertFalse(WatchdogPolicy.shouldRevive(isPersistent = true, isServiceRunning = true))
    }

    @Test
    fun deliberatelyStoppedServiceIsNeverRevived() {
        assertFalse(WatchdogPolicy.shouldRevive(isPersistent = false, isServiceRunning = false))
        assertFalse(WatchdogPolicy.shouldRevive(isPersistent = false, isServiceRunning = true))
    }

    @Test
    fun nextTriggerStaysWithinTheIdleFriendlyInterval() {
        assertEquals(900_000L, WatchdogPolicy.INTERVAL_MS)
        assertEquals(1_000_000L + WatchdogPolicy.INTERVAL_MS, WatchdogPolicy.nextTriggerAt(1_000_000L))
    }
}
