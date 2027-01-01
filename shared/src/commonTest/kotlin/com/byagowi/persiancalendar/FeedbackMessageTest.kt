package com.byagowi.persiancalendar

import com.byagowi.persiancalendar.ui.about.hasFeedbackMessage
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FeedbackMessageTest {
    @Test
    fun requiresTextBesidesDeviceInformation() {
        val report =
            """
            ===Device Information===
            Manufacturer: Google
            Model: Pixel
            Android Version: 15
            App Version Code: com.byagowi.persiancalendar 123
            Standby Bucket: Active
            """.trimIndent()
        assertFalse(hasFeedbackMessage(""))
        assertFalse(hasFeedbackMessage(" \t\n "))
        assertFalse(hasFeedbackMessage(" ===Device Information=== "))
        assertFalse(hasFeedbackMessage("\n $report\r\n"))
        assertTrue(hasFeedbackMessage(" Hello "))
        assertTrue(hasFeedbackMessage("Hello\n$report"))
        assertTrue(hasFeedbackMessage("$report\nHello"))
    }
}
