package com.businesspilot.data

import com.businesspilot.data.util.InvoiceStatusCalculator
import com.businesspilot.domain.model.InvoiceStatus
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.concurrent.TimeUnit

class InvoiceStatusCalculatorTest {

    private val now = 1000000000000L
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
    fun computeInvoiceStatus_dueSoonInvoice_returnsDueSoonOrTomorrow() {
        val (status, badge) = InvoiceStatusCalculator.computeInvoiceStatus(
            dueDateEpochMillis = now + (1 * dayInMillis),
            isPaid = false,
            nowMillis = now
        )
        assertEquals(InvoiceStatus.DUE_SOON, status)
        assertEquals("Due Tomorrow", badge)
    }

    @Test
    fun computeInvoiceStatus_futureInvoice_returnsUnpaid() {
        val (status, badge) = InvoiceStatusCalculator.computeInvoiceStatus(
            dueDateEpochMillis = now + (10 * dayInMillis),
            isPaid = false,
            nowMillis = now
        )
        assertEquals(InvoiceStatus.UNPAID, status)
        assertEquals("Unpaid", badge)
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
