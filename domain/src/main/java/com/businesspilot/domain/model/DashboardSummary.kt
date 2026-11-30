package com.businesspilot.domain.model

data class DashboardSummary(
    val outstandingAmount: String,
    val overdueAmount: String,
    val dueSoonAmount: String,
    val paidAmount: String,
    val activities: List<PaymentActivity>,
    val aiRecommendation: String,
    val oldestOverdueInvoiceId: String? = null
)
