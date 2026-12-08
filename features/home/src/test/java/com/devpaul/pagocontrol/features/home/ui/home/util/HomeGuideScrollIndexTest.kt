package com.devpaul.pagocontrol.features.home.ui.home.util

import org.junit.Assert.assertEquals
import org.junit.Test

class HomeGuideScrollIndexTest {
    @Test
    fun walletTargetsIncludePrivacyAndOptionalPendingAndPermissionRows() {
        assertEquals(
            listOf(4, 5, 6, 7),
            (0..3).map { homeGuideScrollIndex(false, it, true, false) })
        assertEquals(
            listOf(3, 6, 8, 9),
            (0..3).map { homeGuideScrollIndex(false, it, false, true) })
    }

    @Test
    fun mailTargetsIncludeTheExtraTotalsRowAndPendingReview() {
        assertEquals(listOf(4, 6, 8, 9), (0..3).map { homeGuideScrollIndex(true, it, true, true) })
        assertEquals(
            listOf(3, 7, 8, 9),
            (0..3).map { homeGuideScrollIndex(true, it, false, false) })
    }
}
