package com.businesspilot.feature.clients

import com.businesspilot.domain.model.InvoiceStatus
import com.businesspilot.domain.repository.FakeClientRepository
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
class ClientProfileViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var repository: FakeClientRepository
    private lateinit var viewModel: ClientProfileViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        repository = FakeClientRepository()
        viewModel = ClientProfileViewModel("client_abc", repository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun uiState_loadsClientProfileWithLifetimeStats() = runTest {
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        val state = viewModel.uiState.value
        assertTrue(state is ClientProfileUiState.Success)
        val successState = state as ClientProfileUiState.Success

        assertEquals("ABC Studio", successState.profile.summary.companyName)
        assertEquals("John", successState.profile.summary.contactPerson)
        assertEquals("john@example.com", successState.profile.summary.email)
        assertEquals(12, successState.profile.summary.totalInvoicesCount)
        assertEquals("$2,400", successState.profile.summary.formattedOutstandingAmount)

        collectJob.cancel()
    }

    @Test
    fun uiState_paymentHistory_hasCorrectOrderingAndStatuses() = runTest {
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        val state = viewModel.uiState.value as ClientProfileUiState.Success
        val paymentHistory = state.profile.paymentHistory

        assertEquals(3, paymentHistory.size)
        assertEquals("Invoice #101", paymentHistory[0].invoiceNumber)
        assertEquals(InvoiceStatus.PAID, paymentHistory[0].status)
        assertEquals("Invoice #102", paymentHistory[1].invoiceNumber)
        assertEquals(InvoiceStatus.PAID, paymentHistory[1].status)
        assertEquals("Invoice #103", paymentHistory[2].invoiceNumber)
        assertEquals(InvoiceStatus.OVERDUE, paymentHistory[2].status)

        collectJob.cancel()
    }

    @Test
    fun uiState_communicationHistory_hasChronologicalEvents() = runTest {
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        val state = viewModel.uiState.value as ClientProfileUiState.Success
        val commHistory = state.profile.communicationHistory

        assertEquals(3, commHistory.size)
        assertEquals("First reminder sent", commHistory[0].title)
        assertEquals("Second reminder sent", commHistory[1].title)
        assertEquals("Client replied", commHistory[2].title)

        collectJob.cancel()
    }

    @Test
    fun clientsListUiState_loadsAllClients() = runTest {
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.clientsListUiState.collect()
        }

        val state = viewModel.clientsListUiState.value
        assertTrue(state is ClientsListUiState.Success)
        val successState = state as ClientsListUiState.Success
        assertEquals(2, successState.clients.size)
        assertEquals("ABC Studio", successState.clients[0].companyName)

        collectJob.cancel()
    }
}
