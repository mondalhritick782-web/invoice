package com.businesspilot.feature.invoices

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.businesspilot.domain.model.InvoiceFilter
import com.businesspilot.domain.model.InvoiceListItem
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
        val trimmedQuery = query.trim()

        val matching = rawInvoices.filter { item ->
            val matchesFilter = when (filter) {
                InvoiceFilter.ALL -> true
                InvoiceFilter.OVERDUE -> item.status == InvoiceStatus.OVERDUE
                InvoiceFilter.DUE_SOON -> item.status == InvoiceStatus.DUE_SOON || item.status == InvoiceStatus.UNPAID
                InvoiceFilter.PAID -> item.status == InvoiceStatus.PAID
            }

            val matchesQuery = trimmedQuery.isBlank() ||
                    item.invoiceNumber.contains(trimmedQuery, ignoreCase = true) ||
                    item.clientName.contains(trimmedQuery, ignoreCase = true)

            matchesFilter && matchesQuery
        }

        val sorted = sortInvoices(matching, filter)

        if (sorted.isEmpty()) {
            InvoicesUiState.EmptyFilterResult(
                selectedFilter = filter,
                searchQuery = query
            )
        } else {
            InvoicesUiState.Success(
                invoices = sorted,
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

    companion object {
        fun sortInvoices(invoices: List<InvoiceListItem>, filter: InvoiceFilter): List<InvoiceListItem> {
            val overdueComparator = compareBy<InvoiceListItem> { it.dueDateEpochMillis }
                .thenBy { extractInvoiceNumber(it.invoiceNumber) }

            val upcomingComparator = compareBy<InvoiceListItem> { it.dueDateEpochMillis }
                .thenBy { extractInvoiceNumber(it.invoiceNumber) }

            val paidComparator = compareByDescending<InvoiceListItem> { it.updatedAtEpochMillis }
                .thenByDescending { extractInvoiceNumber(it.invoiceNumber) }

            return when (filter) {
                InvoiceFilter.ALL -> {
                    val overdue = invoices.filter { it.status == InvoiceStatus.OVERDUE }
                        .sortedWith(overdueComparator)
                    val upcoming = invoices.filter { it.status == InvoiceStatus.DUE_SOON || it.status == InvoiceStatus.UNPAID }
                        .sortedWith(upcomingComparator)
                    val paid = invoices.filter { it.status == InvoiceStatus.PAID }
                        .sortedWith(paidComparator)
                    overdue + upcoming + paid
                }
                InvoiceFilter.OVERDUE -> {
                    invoices.sortedWith(overdueComparator)
                }
                InvoiceFilter.DUE_SOON -> {
                    invoices.sortedWith(upcomingComparator)
                }
                InvoiceFilter.PAID -> {
                    invoices.sortedWith(paidComparator)
                }
            }
        }

        private fun extractInvoiceNumber(invoiceNumber: String): Int {
            return invoiceNumber.replace("[^0-9]".toRegex(), "").toIntOrNull() ?: 0
        }
    }
}
