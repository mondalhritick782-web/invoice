package com.businesspilot.domain.model

data class InvoiceDetail(
    val invoiceId: String,
    val invoiceNumber: String,
    val clientId: String,
    val clientName: String,
    val clientContactName: String,
    val clientEmail: String,
    val formattedAmount: String,
    val dueDateFormatted: String,
    val daysOverdue: Int,
    val status: InvoiceStatus
)
