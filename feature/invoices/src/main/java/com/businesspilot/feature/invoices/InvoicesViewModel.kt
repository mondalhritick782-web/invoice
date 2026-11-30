package com.businesspilot.feature.invoices

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.businesspilot.domain.model.InvoiceFilter
import com.businesspilot.domain.model.InvoiceStatus
import com.businesspilot.domain.repository.FakeInvoiceRepository
import com.businesspilot.domain.repository.InvoiceRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class InvoicesViewModel(
    initialFilter: InvoiceFilter = InvoiceFilter.ALL,
    private val repository: InvoiceRepository = FakeInvoiceRepository()
) : ViewModel() {

    private val selectedFilter = MutableStateFlow(initialFilter)
    private val searchQuery = MutableStateFlow("")

    val uiState: StateFlow<InvoicesUiState> = combine(
        repository.observeInvoices(),
        selectedFilter,
        searchQuery
    ) { rawInvoices, filter, query ->
        val filtered = rawInvoices.filter { item ->
            val matchesFilter = when (filter) {
                InvoiceFilter.ALL -> true
                InvoiceFilter.OVERDUE -> item.status == InvoiceStatus.OVERDUE
                InvoiceFilter.DUE_SOON -> item.status == InvoiceStatus.DUE_SOON
                InvoiceFilter.PAID -> item.status == InvoiceStatus.PAID
            }

            val matchesQuery = query.isBlank() ||
                    item.invoiceNumber.contains(query, ignoreCase = true) ||
                    item.clientName.contains(query, ignoreCase = true)

            matchesFilter && matchesQuery
        }

        if (filtered.isEmpty()) {
            InvoicesUiState.EmptyFilterResult(
                selectedFilter = filter,
                searchQuery = query
            )
        } else {
            InvoicesUiState.Success(
                invoices = filtered,
                selectedFilter = filter,
                searchQuery = query
            )
        }
    }.catch { throwable ->
        emit(InvoicesUiState.Error(throwable.message ?: "Failed to load invoices."))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = InvoicesUiState.Loading
    )

    fun onFilterSelected(filter: InvoiceFilter) {
        selectedFilter.value = filter
    }

    fun onSearchQueryChanged(query: String) {
        searchQuery.value = query
    }

    fun clearFilters() {
        selectedFilter.value = InvoiceFilter.ALL
        searchQuery.value = ""
    }

    class Factory(
        private val initialFilter: InvoiceFilter = InvoiceFilter.ALL,
        private val repository: InvoiceRepository = FakeInvoiceRepository()
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return InvoicesViewModel(initialFilter, repository) as T
        }
    }
}
