package com.businesspilot.domain.model

data class InvoiceDetail(
    val invoiceId: String,
    val invoiceNumber: String,
    val clientId: String,
    val clientName: String,
    val clientContactName: String,
    val clientEmail: String,
    val clientPhone: String = "",
    val formattedAmount: String,
    val amount: Double = 0.0,
    val currency: String = "USD",
    val dueDateFormatted: String,
    val daysOverdue: Int,
    val status: InvoiceStatus
)
