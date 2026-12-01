package com.businesspilot.data

import com.businesspilot.data.util.InvoiceStatusCalculator
import com.businesspilot.domain.model.InvoiceStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.TimeUnit

class InvoiceStatusCalculatorTest {

    private val now = 1765000000000L
    private val dayInMillis = TimeUnit.DAYS.toMillis(1)

    @Test
    fun computeInvoiceStatus_paidInvoice_returnsPaid() {
        val (status, badge) = InvoiceStatusCalculator.computeInvoiceStatus(
            dueDateEpochMillis = now - 1000,
            isPaid = true,
            nowMillis = now
        )
        assertEquals(InvoiceStatus.PAID, status)
        assertEquals("Paid", badge)
    }

    @Test
    fun computeInvoiceStatus_overdueInvoice_returnsOverdueAndDays() {
        val (status, badge) = InvoiceStatusCalculator.computeInvoiceStatus(
            dueDateEpochMillis = now - (12 * dayInMillis),
            isPaid = false,
            nowMillis = now
        )
        assertEquals(InvoiceStatus.OVERDUE, status)
        assertEquals("12d Overdue", badge)
    }

    @Test
    fun computeInvoiceStatus_dueTodayInvoice_returnsDueToday() {
        val (status, badge) = InvoiceStatusCalculator.computeInvoiceStatus(
            dueDateEpochMillis = now + TimeUnit.HOURS.toMillis(2),
            isPaid = false,
            nowMillis = now
        )
        assertEquals(InvoiceStatus.DUE_SOON, status)
        assertEquals("Due Today", badge)
    }

    @Test
    fun computeInvoiceStatus_dueTomorrowInvoice_returnsDueTomorrow() {
        val (status, badge) = InvoiceStatusCalculator.computeInvoiceStatus(
            dueDateEpochMillis = now + (1 * dayInMillis),
            isPaid = false,
            nowMillis = now
        )
        assertEquals(InvoiceStatus.DUE_SOON, status)
        assertEquals("Due Tomorrow", badge)
    }

    @Test
    fun computeInvoiceStatus_due5DaysAway_returnsDueIn5Days() {
        val (status, badge) = InvoiceStatusCalculator.computeInvoiceStatus(
            dueDateEpochMillis = now + (5 * dayInMillis),
            isPaid = false,
            nowMillis = now
        )
        assertEquals(InvoiceStatus.DUE_SOON, status)
        assertEquals("Due in 5d", badge)
    }

    @Test
    fun computeInvoiceStatus_due15DaysAway_returnsFormattedDate() {
        val (status, badge) = InvoiceStatusCalculator.computeInvoiceStatus(
            dueDateEpochMillis = now + (15 * dayInMillis),
            isPaid = false,
            nowMillis = now
        )
        assertEquals(InvoiceStatus.DUE_SOON, status)
        assertTrue("Badge should start with 'Due ', got '$badge'", badge.startsWith("Due "))
    }

    @Test
    fun parseCurrencySymbol_extractsCorrectSymbol() {
        assertEquals("$", InvoiceStatusCalculator.parseCurrencySymbol("$ USD"))
        assertEquals("₹", InvoiceStatusCalculator.parseCurrencySymbol("₹ INR"))
        assertEquals("€", InvoiceStatusCalculator.parseCurrencySymbol("€ EUR"))
        assertEquals("£", InvoiceStatusCalculator.parseCurrencySymbol("£ GBP"))
        assertEquals("$", InvoiceStatusCalculator.parseCurrencySymbol("$"))
    }
}
