package com.businesspilot.domain.model

data class NewInvoiceInput(
    val invoiceNumber: String,
    val clientId: String? = null,
    val clientName: String,
    val clientContactName: String = "",
    val clientEmail: String = "",
    val clientPhone: String = "",
    val amount: Double,
    val currency: String = "USD",
    val dueDateEpochMillis: Long,
    val notes: String = ""
)
