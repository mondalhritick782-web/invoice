package com.businesspilot.feature.invoices

import com.businesspilot.domain.model.ClientSummary

data class AddInvoiceUiState(
    val clients: List<ClientSummary> = emptyList(),
    val selectedClientId: String? = null,
    val isNewClient: Boolean = false,
    val clientName: String = "",
    val clientContactName: String = "",
    val clientEmail: String = "",
    val invoiceNumber: String = "#111",
    val amountInput: String = "",
    val dueDateEpochMillis: Long? = null,
    val dueDateFormatted: String = "",
    val notes: String = "",
    val isSaving: Boolean = false,
    val isSavedSuccess: Boolean = false,
    val createdInvoiceNumber: String? = null,
    val errorMessage: String? = null,
    val clientNameError: String? = null,
    val clientEmailError: String? = null,
    val invoiceNumberError: String? = null,
    val amountError: String? = null,
    val dueDateError: String? = null
) {
    val isValid: Boolean
        get() = (if (isNewClient) clientName.isNotBlank() && clientEmail.contains("@") else selectedClientId != null) &&
                invoiceNumber.isNotBlank() &&
                (amountInput.toDoubleOrNull() ?: 0.0) > 0.0 &&
                dueDateEpochMillis != null
}
