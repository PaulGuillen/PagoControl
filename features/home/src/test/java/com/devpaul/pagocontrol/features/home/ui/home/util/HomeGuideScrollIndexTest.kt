package com.devpaul.pagocontrol.features.home.ui.home.util

import org.junit.Assert.assertEquals
import org.junit.Test

class HomeGuideScrollIndexTest {
    @Test
    fun walletTargetsIncludeOptionalPendingAndPermissionRows() {
        assertEquals(
            listOf(3, 4, 5, 6),
            (0..3).map { homeGuideScrollIndex(false, it, true, false) })
        assertEquals(
            listOf(2, 5, 7, 8),
            (0..3).map { homeGuideScrollIndex(false, it, false, true) })
    }

    @Test
    fun mailTargetsIncludeTheExtraTotalsRowAndPendingReview() {
        assertEquals(listOf(3, 5, 7, 8), (0..3).map { homeGuideScrollIndex(true, it, true, true) })
        assertEquals(
            listOf(2, 6, 7, 8),
            (0..3).map { homeGuideScrollIndex(true, it, false, false) })
    }
}
