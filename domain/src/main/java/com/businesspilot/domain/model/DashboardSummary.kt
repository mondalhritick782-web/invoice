package com.businesspilot.domain.model

data class DashboardSummary(
    val outstandingAmount: String,
    val overdueAmount: String,
    val dueSoonAmount: String,
    val paidAmount: String,
    val activities: List<PaymentActivity>,
    val aiRecommendation: String = "",
    val oldestOverdueInvoiceId: String? = null,
    val overdueCount: Int = 0,
    val dueSoonCount: Int = 0,
    val paidCount: Int = 0,
    val unpaidCount: Int = 0,
    val businessName: String = "Your Payment Overview"
)
