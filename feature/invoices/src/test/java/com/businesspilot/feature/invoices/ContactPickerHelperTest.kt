package com.businesspilot.feature.invoices.util

import org.junit.Assert.assertEquals
import org.junit.Test

class ContactPickerHelperTest {

    @Test
    fun normalizePickedPhoneNumber_preservesCountryCodeWithPlus() {
        val input = "+91 98765-43210"
        val expected = "+919876543210"
        assertEquals(expected, normalizePickedPhoneNumber(input))
    }

    @Test
    fun normalizePickedPhoneNumber_stripsParenthesesAndDashes() {
        val input = "(555) 123-4567"
        val expected = "5551234567"
        assertEquals(expected, normalizePickedPhoneNumber(input))
    }

    @Test
    fun normalizePickedPhoneNumber_handlesBlankInput() {
        assertEquals("", normalizePickedPhoneNumber(""))
        assertEquals("", normalizePickedPhoneNumber("   "))
    }

    @Test
    fun normalizePickedPhoneNumber_handlesFormattedInternationalNumber() {
        val input = " +1 (800) 555-0199 "
        val expected = "+18005550199"
        assertEquals(expected, normalizePickedPhoneNumber(input))
    }

    @Test
    fun normalizePickedPhoneNumber_handlesPlainDigits() {
        assertEquals("9876543210", normalizePickedPhoneNumber("9876543210"))
    }
}
