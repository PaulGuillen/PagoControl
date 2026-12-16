package com.devpaul.pagocontrol.platform.notifications

import java.util.Locale

enum class DeviceBatteryFamily { XIAOMI, HUAWEI, SAMSUNG, OPPO, VIVO, MOTOROLA, OTHER }

object DeviceBatteryPolicy {
    fun family(manufacturer: String, brand: String): DeviceBatteryFamily {
        val names = listOf(manufacturer, brand).map { it.lowercase(Locale.ROOT) }
        return when {
            names.any { it in setOf("xiaomi", "redmi", "poco") } -> DeviceBatteryFamily.XIAOMI
            names.any { it in setOf("huawei", "honor") } -> DeviceBatteryFamily.HUAWEI
            "samsung" in names -> DeviceBatteryFamily.SAMSUNG
            names.any { it in setOf("oppo", "realme", "oneplus") } -> DeviceBatteryFamily.OPPO
            names.any { it in setOf("vivo", "iqoo") } -> DeviceBatteryFamily.VIVO
            "motorola" in names -> DeviceBatteryFamily.MOTOROLA
            else -> DeviceBatteryFamily.OTHER
        }
    }

    fun shouldRequest(notificationPermissionFinished: Boolean, ignoring: Boolean, attempted: Boolean): Boolean =
        notificationPermissionFinished && !ignoring && !attempted
}
