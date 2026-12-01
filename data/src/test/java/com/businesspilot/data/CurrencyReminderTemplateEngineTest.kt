package com.businesspilot.data

import com.businesspilot.data.generator.CurrencyReminderTemplateEngine
import com.businesspilot.domain.model.InvoiceDetail
import com.businesspilot.domain.model.InvoiceStatus
import com.businesspilot.domain.model.ReminderTone
import com.businesspilot.domain.model.UserProfile
import com.businesspilot.domain.model.UserSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CurrencyReminderTemplateEngineTest {

    private val engine = CurrencyReminderTemplateEngine()

    private val testSettings = UserSettings(
        businessName = "Test Biz",
        senderName = "John Doe",
        senderEmail = "john@biz.com",
        defaultCurrencySymbol = "$ USD",
        defaultReminderTone = ReminderTone.PROFESSIONAL,
        autoAttachSignature = true,
        overdueNotificationEnabled = true
    )

    private val testProfileWithPayment = UserProfile(
        id = "user_1",
        fullName = "John Doe",
        businessName = "Test Biz",
        paymentDetails = "UPI: business@okaxis",
        onboardingCompleted = true
    )

    private val testProfileNoPayment = UserProfile(
        id = "user_1",
        fullName = "John Doe",
        businessName = "Test Biz",
        paymentDetails = "   ",
        onboardingCompleted = true
    )

    private val overdueDetail = InvoiceDetail(
        invoiceId = "inv_1",
        invoiceNumber = "Invoice #101",
        clientId = "client_1",
        clientName = "Acme Corp",
        clientContactName = "Jane Smith",
        clientEmail = "jane@acme.com",
        formattedAmount = "$1,500",
        amount = 1500.0,
        currency = "USD",
        dueDateFormatted = "15 December",
        daysOverdue = 10,
        status = InvoiceStatus.OVERDUE
    )

    private val futureDetail = InvoiceDetail(
        invoiceId = "inv_2",
        invoiceNumber = "Invoice #115",
        clientId = "client_1",
        clientName = "Rahul Traders",
        clientContactName = "Rahul",
        clientEmail = "rahul@traders.com",
        formattedAmount = "₹4,522",
        amount = 4522.0,
        currency = "INR",
        dueDateFormatted = "15 Dec",
        daysOverdue = 0,
        status = InvoiceStatus.DUE_SOON
    )

    @Test
    fun paymentDetails_includedInAllTones_whenPresent() {
        val tones = ReminderTone.entries
        for (tone in tones) {
            val result = engine.generate(overdueDetail, tone, testSettings, testProfileWithPayment)
            assertTrue(result.isSuccess)
            val msg = result.getOrThrow().message
            assertTrue("Tone $tone should contain 'Payment Details:'", msg.contains("Payment Details:"))
            assertTrue("Tone $tone should contain 'UPI: business@okaxis'", msg.contains("UPI: business@okaxis"))
            assertTrue("Payment Details should be before signature", msg.indexOf("Payment Details:") < msg.indexOf("Best regards,"))
        }
    }

    @Test
    fun paymentDetails_omitted_whenBlankOrWhitespace() {
        val tones = ReminderTone.entries
        for (tone in tones) {
            val result = engine.generate(overdueDetail, tone, testSettings, testProfileNoPayment)
            assertTrue(result.isSuccess)
            val msg = result.getOrThrow().message
            assertFalse("Tone $tone should NOT contain 'Payment Details:'", msg.contains("Payment Details:"))
        }
    }

    @Test
    fun testAllCurrenciesAndTonesProduceValidReminders() {
        val currencies = listOf("INR", "USD", "GBP", "EUR", "UNKNOWN_CURRENCY")
        val tones = ReminderTone.entries

        for (currency in currencies) {
            for (tone in tones) {
                val detail = overdueDetail.copy(currency = currency)
                val result = engine.generate(detail, tone, testSettings, testProfileWithPayment)
                assertTrue(result.isSuccess)
                val reminder = result.getOrThrow()
                assertEquals(tone, reminder.tone)
                assertTrue(reminder.message.isNotBlank())
                assertTrue(reminder.message.contains("Invoice #101"))
                assertTrue(reminder.message.contains("Jane Smith"))
                assertTrue(reminder.message.contains("10")) // days overdue
            }
        }
    }

    @Test
    fun testFutureInvoicesGeneratePolitePreDueDateMessage_withoutWordOverdue() {
        val tones = listOf(ReminderTone.FRIENDLY, ReminderTone.PROFESSIONAL, ReminderTone.FIRM, ReminderTone.FINAL_REMINDER)
        for (tone in tones) {
            val result = engine.generate(futureDetail, tone, testSettings, testProfileWithPayment)
            assertTrue(result.isSuccess)
            val reminder = result.getOrThrow()
            val msg = reminder.message
            assertFalse("Future invoice message should not contain 'overdue', got: $msg", msg.contains("overdue", ignoreCase = true))
            assertTrue("Message should contain due date '15 Dec'", msg.contains("15 Dec"))
            assertTrue("Message should contain invoice number 'Invoice #115'", msg.contains("Invoice #115"))
        }
    }

    @Test
    fun testCurrencyFormattingPerCode() {
        val inrDetail = overdueDetail.copy(currency = "INR", amount = 25000.0)
        val inrResult = engine.generate(inrDetail, ReminderTone.FRIENDLY, testSettings, testProfileWithPayment)
        assertTrue(inrResult.getOrThrow().message.contains("₹"))

        val gbpDetail = overdueDetail.copy(currency = "GBP", amount = 1200.0)
        val gbpResult = engine.generate(gbpDetail, ReminderTone.FRIENDLY, testSettings, testProfileWithPayment)
        assertTrue(gbpResult.getOrThrow().message.contains("£"))

        val eurDetail = overdueDetail.copy(currency = "EUR", amount = 850.0)
        val eurResult = engine.generate(eurDetail, ReminderTone.FRIENDLY, testSettings, testProfileWithPayment)
        assertTrue(gbpResult.getOrThrow().message.contains("€") || eurResult.getOrThrow().message.contains("€"))
    }

    @Test
    fun testUnknownCurrencyUsesFallbackTemplate() {
        val unknownDetail = overdueDetail.copy(currency = "JPY", amount = 50000.0)
        val result = engine.generate(unknownDetail, ReminderTone.FIRM, testSettings, testProfileWithPayment)
        assertTrue(result.isSuccess)
        val reminder = result.getOrThrow()
        assertTrue(reminder.message.contains("Invoice #101"))
    }
}
