package com.businesspilot.feature.invoices

import com.businesspilot.domain.model.InvoiceFilter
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
    fun initialUiState_loadsAllSampleInvoices() = runTest {
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        val state = viewModel.uiState.value
        assertTrue(state is InvoicesUiState.Success)
        val successState = state as InvoicesUiState.Success
        assertEquals(5, successState.invoices.size)
        assertEquals(InvoiceFilter.ALL, successState.selectedFilter)

        collectJob.cancel()
    }

    @Test
    fun filterByOverdue_returnsOnlyOverdueInvoices() = runTest {
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        viewModel.onFilterSelected(InvoiceFilter.OVERDUE)
        val state = viewModel.uiState.value
        assertTrue(state is InvoicesUiState.Success)
        val successState = state as InvoicesUiState.Success
        assertEquals(2, successState.invoices.size)
        assertTrue(successState.invoices.all { it.status == InvoiceStatus.OVERDUE })

        collectJob.cancel()
    }

    @Test
    fun filterByDueSoon_returnsOnlyDueSoonInvoices() = runTest {
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        viewModel.onFilterSelected(InvoiceFilter.DUE_SOON)
        val state = viewModel.uiState.value
        assertTrue(state is InvoicesUiState.Success)
        val successState = state as InvoicesUiState.Success
        assertEquals(1, successState.invoices.size)
        assertEquals("Invoice #108", successState.invoices.first().invoiceNumber)

        collectJob.cancel()
    }

    @Test
    fun filterByPaid_returnsOnlyPaidInvoices() = runTest {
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
    fun searchByClientName_filtersCorrectly() = runTest {
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        viewModel.onSearchQueryChanged("ABC Studio")
        val state = viewModel.uiState.value
        assertTrue(state is InvoicesUiState.Success)
        val successState = state as InvoicesUiState.Success
        assertEquals(2, successState.invoices.size)
        assertTrue(successState.invoices.all { it.clientName == "ABC Studio" })

        collectJob.cancel()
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
