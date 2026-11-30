package com.businesspilot.domain.model

data class ClientProfile(
    val summary: ClientSummary,
    val paymentHistory: List<ClientPaymentHistoryItem>,
    val communicationHistory: List<CommunicationEvent>
)
