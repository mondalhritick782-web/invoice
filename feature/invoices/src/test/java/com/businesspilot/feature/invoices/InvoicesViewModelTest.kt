package com.businesspilot.feature.invoices

import com.businesspilot.domain.model.InvoiceFilter
import com.businesspilot.domain.model.InvoiceListItem
import com.businesspilot.domain.model.InvoiceStatus
import com.businesspilot.domain.repository.FakeInvoiceRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class InvoicesViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var repository: FakeInvoiceRepository
    private lateinit var viewModel: InvoicesViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        repository = FakeInvoiceRepository()
        viewModel = InvoicesViewModel(InvoiceFilter.ALL, repository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialUiState_loadsAllSampleInvoicesSortedByOverdueUpcomingPaid() = runTest {
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        val state = viewModel.uiState.value
        assertTrue(state is InvoicesUiState.Success)
        val successState = state as InvoicesUiState.Success
        assertEquals(5, successState.invoices.size)
        assertEquals(InvoiceFilter.ALL, successState.selectedFilter)

        val invoiceNumbers = successState.invoices.map { it.invoiceNumber }
        val expectedOrder = listOf("Invoice #104", "Invoice #109", "Invoice #108", "Invoice #110", "Invoice #102")
        assertEquals(expectedOrder, invoiceNumbers)

        collectJob.cancel()
    }

    @Test
    fun filterByOverdue_sortsOldestDueDateFirst() = runTest {
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        viewModel.onFilterSelected(InvoiceFilter.OVERDUE)
        val state = viewModel.uiState.value
        assertTrue(state is InvoicesUiState.Success)
        val successState = state as InvoicesUiState.Success
        assertEquals(2, successState.invoices.size)
        assertTrue(successState.invoices.all { it.status == InvoiceStatus.OVERDUE })

        val invoiceNumbers = successState.invoices.map { it.invoiceNumber }
        assertEquals(listOf("Invoice #104", "Invoice #109"), invoiceNumbers)

        collectJob.cancel()
    }

    @Test
    fun filterByUpcoming_sortsSoonestDueDateFirst() = runTest {
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        viewModel.onFilterSelected(InvoiceFilter.DUE_SOON)
        val state = viewModel.uiState.value
        assertTrue(state is InvoicesUiState.Success)
        val successState = state as InvoicesUiState.Success
        assertEquals(2, successState.invoices.size)

        val invoiceNumbers = successState.invoices.map { it.invoiceNumber }
        assertEquals(listOf("Invoice #108", "Invoice #110"), invoiceNumbers)

        collectJob.cancel()
    }

    @Test
    fun filterByPaid_returnsOnlyPaidInvoicesSortedCorrectly() = runTest {
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        viewModel.onFilterSelected(InvoiceFilter.PAID)
        val state = viewModel.uiState.value
        assertTrue(state is InvoicesUiState.Success)
        val successState = state as InvoicesUiState.Success
        assertEquals(1, successState.invoices.size)
        assertEquals("Invoice #102", successState.invoices.first().invoiceNumber)

        collectJob.cancel()
    }

    @Test
    fun searchByClientName_trimmedAndCaseInsensitive_filtersCorrectly() = runTest {
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        viewModel.onSearchQueryChanged("   abc studio   ")
        val state = viewModel.uiState.value
        assertTrue(state is InvoicesUiState.Success)
        val successState = state as InvoicesUiState.Success
        assertEquals(2, successState.invoices.size)
        assertTrue(successState.invoices.all { it.clientName == "ABC Studio" })

        collectJob.cancel()
    }

    @Test
    fun searchByInvoiceNumber_trimmedAndCaseInsensitive_filtersCorrectly() = runTest {
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        viewModel.onSearchQueryChanged("  108  ")
        val state = viewModel.uiState.value
        assertTrue(state is InvoicesUiState.Success)
        val successState = state as InvoicesUiState.Success
        assertEquals(1, successState.invoices.size)
        assertEquals("Invoice #108", successState.invoices.first().invoiceNumber)

        collectJob.cancel()
    }

    @Test
    fun sortInvoicesHelper_verifiesDeterministicSortOrder() {
        val now = 1700000000000L
        val dayMs = 86400000L

        val paid1 = InvoiceListItem("1", "Invoice #101", "c1", "Client A", "$100", InvoiceStatus.PAID, "Paid", now - 30 * dayMs, updatedAtEpochMillis = 2000L)
        val paid2 = InvoiceListItem("2", "Invoice #105", "c2", "Client B", "$200", InvoiceStatus.PAID, "Paid", now - 20 * dayMs, updatedAtEpochMillis = 5000L)
        val overdueOld = InvoiceListItem("3", "Invoice #102", "c3", "Client C", "$300", InvoiceStatus.OVERDUE, "10d Overdue", now - 10 * dayMs)
        val overdueRecent = InvoiceListItem("4", "Invoice #103", "c4", "Client D", "$400", InvoiceStatus.OVERDUE, "2d Overdue", now - 2 * dayMs)
        val upcomingSoon = InvoiceListItem("5", "Invoice #104", "c5", "Client E", "$500", InvoiceStatus.DUE_SOON, "Due Tomorrow", now + 1 * dayMs)
        val upcomingLater = InvoiceListItem("6", "Invoice #106", "c6", "Client F", "$600", InvoiceStatus.DUE_SOON, "Due in 5d", now + 5 * dayMs)

        val allInvoices = listOf(paid1, paid2, overdueRecent, overdueOld, upcomingLater, upcomingSoon)

        val sortedAll = InvoicesViewModel.sortInvoices(allInvoices, InvoiceFilter.ALL)
        val expectedAllIds = listOf("3", "4", "5", "6", "2", "1")
        assertEquals(expectedAllIds, sortedAll.map { it.invoiceId })

        val sortedPaid = InvoicesViewModel.sortInvoices(listOf(paid1, paid2), InvoiceFilter.PAID)
        assertEquals(listOf("2", "1"), sortedPaid.map { it.invoiceId })
    }

    @Test
    fun emptyFilterResult_whenSearchMatchesNothing() = runTest {
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        viewModel.onSearchQueryChanged("NonExistentCompany")
        val state = viewModel.uiState.value
        assertTrue(state is InvoicesUiState.EmptyFilterResult)

        viewModel.clearFilters()
        val clearedState = viewModel.uiState.value
        assertTrue(clearedState is InvoicesUiState.Success)
        assertEquals(5, (clearedState as InvoicesUiState.Success).invoices.size)

        collectJob.cancel()
    }
}
