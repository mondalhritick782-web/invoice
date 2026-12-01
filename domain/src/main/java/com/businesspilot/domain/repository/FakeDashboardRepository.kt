package com.businesspilot.domain.repository

import com.businesspilot.domain.model.DashboardSummary
import com.businesspilot.domain.model.InvoiceStatus
import com.businesspilot.domain.model.PaymentActivity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

class FakeDashboardRepository : DashboardRepository {
    override fun getDashboardSummary(): Flow<DashboardSummary> {
        return flowOf(
            DashboardSummary(
                outstandingAmount = "$8,450",
                overdueAmount = "$3,200",
                dueSoonAmount = "$1,250",
                paidAmount = "$4,000",
                overdueCount = 1,
                dueSoonCount = 1,
                paidCount = 1,
                unpaidCount = 2,
                activities = listOf(
                    PaymentActivity(
                        id = "104",
                        invoiceNumber = "Invoice #104",
                        clientName = "ABC Studio",
                        statusSubtitle = "12d Overdue",
                        status = InvoiceStatus.OVERDUE,
                        amountFormatted = "$1,200",
                        dueDateEpochMillis = System.currentTimeMillis() - 12 * 86400000L
                    ),
                    PaymentActivity(
                        id = "108",
                        invoiceNumber = "Invoice #108",
                        clientName = "Pixel Labs",
                        statusSubtitle = "Due Tomorrow",
                        status = InvoiceStatus.DUE_SOON,
                        amountFormatted = "$1,250",
                        dueDateEpochMillis = System.currentTimeMillis() + 86400000L
                    ),
                    PaymentActivity(
                        id = "109",
                        invoiceNumber = "Invoice #109",
                        clientName = "Nova Media",
                        statusSubtitle = "Paid",
                        status = InvoiceStatus.PAID,
                        amountFormatted = "$2,000",
                        dueDateEpochMillis = System.currentTimeMillis() - 86400000L
                    )
                ),
                aiRecommendation = "1 invoice needs attention. Start with your oldest overdue invoice.",
                oldestOverdueInvoiceId = "104"
            )
        )
    }
}
