package com.businesspilot.domain.model

data class PaymentActivity(
    val id: String,
    val invoiceNumber: String,
    val statusSubtitle: String,
    val status: InvoiceStatus,
    val amountFormatted: String
)
