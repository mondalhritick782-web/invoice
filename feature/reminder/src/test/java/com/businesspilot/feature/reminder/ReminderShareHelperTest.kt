package com.businesspilot.feature.reminder

import com.businesspilot.feature.reminder.util.ReminderShareHelper
import org.junit.Assert.assertEquals
import org.junit.Test

class ReminderShareHelperTest {

    @Test
    fun sanitizePhoneNumber_stripsNonDigitsAndLeadingPlus() {
        assertEquals("14155552671", ReminderShareHelper.sanitizePhoneNumber("+1 (415) 555-2671"))
        assertEquals("919876543210", ReminderShareHelper.sanitizePhoneNumber("+91 98765-43210"))
        assertEquals("", ReminderShareHelper.sanitizePhoneNumber(null))
        assertEquals("", ReminderShareHelper.sanitizePhoneNumber("   "))
    }

    @Test
    fun buildWhatsAppUrlString_constructsCorrectUrl() {
        val url = ReminderShareHelper.buildWhatsAppUrlString("+1 (415) 555-2671", "Hello World")
        assertEquals("https://wa.me/14155552671?text=Hello%20World", url)

        val urlNoPhone = ReminderShareHelper.buildWhatsAppUrlString(null, "Hello World")
        assertEquals("https://wa.me/?text=Hello%20World", urlNoPhone)
    }
}
