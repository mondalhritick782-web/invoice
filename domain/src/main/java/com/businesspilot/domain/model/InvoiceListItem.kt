package com.businesspilot.domain.model

data class InvoiceListItem(
    val invoiceId: String,
    val invoiceNumber: String,
    val clientId: String,
    val clientName: String,
    val formattedAmount: String,
    val status: InvoiceStatus,
    val statusBadgeText: String
)
