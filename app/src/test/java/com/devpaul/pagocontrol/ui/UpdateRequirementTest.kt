package com.devpaul.pagocontrol.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateRequirementTest {
    @Test fun currentVersionDoesNotBlock() {
        val requirement = UpdateRequirement(4, 0)
        requirement.observe(4)
        requirement.observe(3)
        assertFalse(requirement.required)
    }

    @Test fun detectedUpdateSurvivesLaterUnavailableResultsAndRecreation() {
        val requirement = UpdateRequirement(4, 0)
        requirement.observe(6)
        requirement.observe(0)
        requirement.observe(5)
        assertEquals(6, requirement.requiredVersion)
        assertTrue(UpdateRequirement(4, requirement.requiredVersion).required)
    }

    @Test fun installingRequiredVersionClearsTheBlock() {
        assertFalse(UpdateRequirement(6, 6).required)
        assertEquals(0, UpdateRequirement(7, 6).requiredVersion)
    }
}
