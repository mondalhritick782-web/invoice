package com.businesspilot.domain.model

data class NewInvoiceInput(
    val invoiceNumber: String,
    val clientId: String? = null,
    val clientName: String,
    val clientContactName: String,
    val clientEmail: String,
    val amount: Double,
    val dueDateEpochMillis: Long,
    val notes: String = ""
)
