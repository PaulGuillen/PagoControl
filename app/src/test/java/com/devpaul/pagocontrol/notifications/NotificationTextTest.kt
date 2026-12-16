package com.devpaul.pagocontrol.notifications

import org.junit.Assert.assertEquals
import org.junit.Test

class NotificationTextTest {
    @Test fun blankExpandedTextDoesNotHidePayment() {
        val payment = "Oscar Gui* te envi\u00f3 un pago por S/ 10.00"
        assertEquals(payment, notificationText("", payment, null))
        assertEquals(payment, notificationText("  \n", payment, arrayOf("summary")))
    }

    @Test fun prefersExpandedContentAndFallsBackToLines() {
        assertEquals("full payment", notificationText("full payment", "short", null))
        assertEquals("first\nsecond", notificationText(null, "", arrayOf("first", "second")))
        assertEquals("", notificationText(null, null, null))
    }
}
