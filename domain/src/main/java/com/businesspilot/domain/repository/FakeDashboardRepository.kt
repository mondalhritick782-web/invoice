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
                activities = listOf(
                    PaymentActivity(
                        id = "104",
                        invoiceNumber = "Invoice #104",
                        statusSubtitle = "12 days overdue",
                        status = InvoiceStatus.OVERDUE,
                        amountFormatted = "$1,200"
                    ),
                    PaymentActivity(
                        id = "108",
                        invoiceNumber = "Invoice #108",
                        statusSubtitle = "Due tomorrow",
                        status = InvoiceStatus.DUE_SOON,
                        amountFormatted = "$1,250"
                    ),
                    PaymentActivity(
                        id = "109",
                        invoiceNumber = "Invoice #109",
                        statusSubtitle = "Paid yesterday",
                        status = InvoiceStatus.PAID,
                        amountFormatted = "$2,000"
                    )
                ),
                aiRecommendation = "3 invoices need attention. Start with your oldest overdue invoice.",
                oldestOverdueInvoiceId = "104"
            )
        )
    }
}
