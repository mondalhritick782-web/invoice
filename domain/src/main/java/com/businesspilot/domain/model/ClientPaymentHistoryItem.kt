package com.businesspilot.domain.model

data class ClientPaymentHistoryItem(
    val invoiceId: String,
    val invoiceNumber: String,
    val formattedDate: String,
    val formattedAmount: String,
    val status: InvoiceStatus
)
