package com.businesspilot.domain.model

data class ClientSummary(
    val clientId: String,
    val companyName: String,
    val contactPerson: String,
    val email: String,
    val totalInvoicesCount: Int,
    val formattedOutstandingAmount: String
)
