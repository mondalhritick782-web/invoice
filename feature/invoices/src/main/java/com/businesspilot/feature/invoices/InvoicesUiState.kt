package com.businesspilot.feature.invoices

import com.businesspilot.domain.model.InvoiceFilter
import com.businesspilot.domain.model.InvoiceListItem

sealed interface InvoicesUiState {
    data object Loading : InvoicesUiState
    data class Success(
        val invoices: List<InvoiceListItem>,
        val selectedFilter: InvoiceFilter = InvoiceFilter.ALL,
        val searchQuery: String = ""
    ) : InvoicesUiState
    data class EmptyFilterResult(
        val selectedFilter: InvoiceFilter,
        val searchQuery: String
    ) : InvoicesUiState
    data class Error(val message: String) : InvoicesUiState
}
