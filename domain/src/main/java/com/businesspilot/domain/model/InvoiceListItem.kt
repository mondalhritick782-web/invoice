package com.businesspilot.domain.model

data class InvoiceListItem(
    val invoiceId: String,
    val invoiceNumber: String,
    val clientId: String,
    val clientName: String,
    val formattedAmount: String,
    val status: InvoiceStatus,
    val statusBadgeText: String,
    val dueDateEpochMillis: Long = 0L,
    val updatedAtEpochMillis: Long = 0L
)
