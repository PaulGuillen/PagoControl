package com.devpaul.pagocontrol.platform.notifications

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceBatteryPolicyTest {
    @Test fun recognizesManufacturersAndBrandAliasesIgnoringCase() {
        mapOf(
            "Xiaomi" to DeviceBatteryFamily.XIAOMI, "Redmi" to DeviceBatteryFamily.XIAOMI,
            "POCO" to DeviceBatteryFamily.XIAOMI, "Huawei" to DeviceBatteryFamily.HUAWEI,
            "HONOR" to DeviceBatteryFamily.HUAWEI, "Samsung" to DeviceBatteryFamily.SAMSUNG,
            "Oppo" to DeviceBatteryFamily.OPPO, "Realme" to DeviceBatteryFamily.OPPO,
            "OnePlus" to DeviceBatteryFamily.OPPO, "Vivo" to DeviceBatteryFamily.VIVO,
            "Motorola" to DeviceBatteryFamily.MOTOROLA,
        ).forEach { (brand, expected) ->
            assertEquals(expected, DeviceBatteryPolicy.family("unknown", brand))
            assertEquals(expected, DeviceBatteryPolicy.family(brand, "unknown"))
        }
        assertEquals(DeviceBatteryFamily.OTHER, DeviceBatteryPolicy.family("Google", "google"))
    }

    @Test fun requestsAfterNotificationDialogOnlyOnceAndWithoutExistingExemption() {
        assertTrue(DeviceBatteryPolicy.shouldRequest(true, false, false))
        assertFalse(DeviceBatteryPolicy.shouldRequest(false, false, false))
        assertFalse(DeviceBatteryPolicy.shouldRequest(true, true, false))
        assertFalse(DeviceBatteryPolicy.shouldRequest(true, false, true))
    }
}
