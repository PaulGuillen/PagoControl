package com.devpaul.pagocontrol.ui

/** A confirmed update stays mandatory until that version is installed. */
class UpdateRequirement(
    private val installedVersion: Int,
    rememberedVersion: Int,
) {
    var requiredVersion: Int = rememberedVersion.takeIf { it > installedVersion } ?: 0
        private set

    val required: Boolean get() = requiredVersion > installedVersion

    fun observe(availableVersion: Int) {
        if (availableVersion > installedVersion) {
            requiredVersion = maxOf(requiredVersion, availableVersion)
        }
    }
}
