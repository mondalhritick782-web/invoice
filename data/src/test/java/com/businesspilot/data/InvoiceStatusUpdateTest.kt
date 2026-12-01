package com.businesspilot.data

import com.businesspilot.data.db.entity.InvoiceEntity
import com.businesspilot.data.util.InvoiceStatusCalculator
import com.businesspilot.domain.model.InvoiceStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.TimeUnit

class InvoiceStatusUpdateTest {

    @Test
    fun computeInvoiceStatus_paidInvoice_returnsPaidStatus() {
        val now = System.currentTimeMillis()
        val (status, badge) = InvoiceStatusCalculator.computeInvoiceStatus(now - 10000, isPaid = true)
        assertEquals(InvoiceStatus.PAID, status)
        assertEquals("Paid", badge)
    }

    @Test
    fun computeInvoiceStatus_overdueInvoice_returnsOverdueStatus() {
        val now = System.currentTimeMillis()
        val dayInMillis = TimeUnit.DAYS.toMillis(1)
        val (status, badge) = InvoiceStatusCalculator.computeInvoiceStatus(now - (5 * dayInMillis), isPaid = false)
        assertEquals(InvoiceStatus.OVERDUE, status)
        assertTrue(badge.contains("Overdue"))
    }

    @Test
    fun overdueFilterLogic_filtersOnlyUnpaidOverdueInvoices() {
        val now = System.currentTimeMillis()
        val day = TimeUnit.DAYS.toMillis(1)

        val invoices = listOf(
            InvoiceEntity("1", "INV-1", "c1", 1000.0, now - (10 * day), isPaid = false), // overdue
            InvoiceEntity("2", "INV-2", "c1", 500.0, now - (5 * day), isPaid = true),    // paid (not overdue)
            InvoiceEntity("3", "INV-3", "c1", 2000.0, now + (2 * day), isPaid = false)   // due soon
        )

        val overdueUnpaid = invoices.filter { !it.isPaid && it.dueDateEpochMillis < now }
        assertEquals(1, overdueUnpaid.size)
        assertEquals("1", overdueUnpaid[0].invoiceId)
        assertEquals(1000.0, overdueUnpaid.sumOf { it.amount }, 0.001)
    }
}
