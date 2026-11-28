package com.saebm.smsntfy.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutostartPolicyTest {

    @Test
    fun xiaomiBrandsMapToTheMiuiAutostartScreen() {
        val targets = AutostartPolicy.autostartTargets("Xiaomi", "Redmi")

        assertTrue(targets.isNotEmpty())
        assertEquals("com.miui.securitycenter", targets.first().packageName)
        assertEquals(
            "com.miui.securitycenter/com.miui.permcenter.autostart.AutoStartManagementActivity",
            targets.first().component
        )
    }

    @Test
    fun pocoAndXiaomiBrandsShareTheSameFamily() {
        assertEquals("xiaomi", AutostartPolicy.vendorFamily("Xiaomi", "POCO"))
        assertEquals("xiaomi", AutostartPolicy.vendorFamily("Xiaomi", "Xiaomi"))
    }

    @Test
    fun vendorSkinsRequireManualAutostartWhilePlainAndroidDoesNot() {
        assertTrue(AutostartPolicy.requiresManualAutostart("Xiaomi", "Redmi"))
        assertTrue(AutostartPolicy.requiresManualAutostart("HUAWEI", "HONOR"))
        assertTrue(AutostartPolicy.requiresManualAutostart("OPPO", "realme"))
        assertTrue(AutostartPolicy.requiresManualAutostart("vivo", "iQOO"))
        assertTrue(AutostartPolicy.requiresManualAutostart("samsung", "samsung"))

        assertFalse(AutostartPolicy.requiresManualAutostart("Google", "Pixel"))
        assertFalse(AutostartPolicy.requiresManualAutostart("DOOGEE", "DOOGEE"))
        assertTrue(AutostartPolicy.autostartTargets("DOOGEE", "DOOGEE").isEmpty())
    }

    @Test
    fun everyCandidateComponentIsFullyQualified() {
        val families = listOf(
            "Xiaomi" to "Redmi",
            "HUAWEI" to "HONOR",
            "OPPO" to "realme",
            "vivo" to "iQOO",
            "samsung" to "samsung"
        )

        families.forEach { (manufacturer, brand) ->
            val targets = AutostartPolicy.autostartTargets(manufacturer, brand)
            assertTrue("no targets for $manufacturer", targets.isNotEmpty())
            targets.forEach { target ->
                assertTrue(target.packageName.isNotBlank())
                assertTrue(target.className.isNotBlank())
                assertTrue(target.component.startsWith("${target.packageName}/"))
            }
        }
    }
}
