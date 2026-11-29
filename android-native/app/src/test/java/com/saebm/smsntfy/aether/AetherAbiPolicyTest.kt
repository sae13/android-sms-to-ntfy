package com.saebm.smsntfy.aether

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AetherAbiPolicyTest {
    @Test
    fun selectsOnlyPackagedAndroidAbis() {
        assertEquals("arm64-v8a", AetherBinaryManager.selectAbi(listOf("arm64-v8a", "armeabi-v7a")))
        assertEquals("armeabi-v7a", AetherBinaryManager.selectAbi(listOf("armeabi-v7a")))
        assertNull(AetherBinaryManager.selectAbi(listOf("x86_64", "x86")))
    }

    @Test
    fun mapsSupportedAbisToPackagedExecutableNames() {
        assertEquals("libaether.so", AetherBinaryManager.libraryName("arm64-v8a"))
        assertEquals("libaether.so", AetherBinaryManager.libraryName("armeabi-v7a"))
        assertNull(AetherBinaryManager.libraryName("x86_64"))
        assertNull(AetherBinaryManager.libraryName("x86"))
    }

    @Test
    fun platformsBelowTheBinaryFloorAreRejected() {
        // Aether 2.4.0 links against API 29; the app still installs on API 24.
        assertFalse(AetherBinaryManager.isSupportedPlatform(24))
        assertFalse(AetherBinaryManager.isSupportedPlatform(28))
        assertTrue(AetherBinaryManager.isSupportedPlatform(29))
        assertTrue(AetherBinaryManager.isSupportedPlatform(34))
    }
}
