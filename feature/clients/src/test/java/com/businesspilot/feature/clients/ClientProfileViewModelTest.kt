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
    fun updateClient_updatesClientInformation() = runTest {
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        var success = false
        viewModel.updateClient("ABC Studio Updated", "+199988877", "updated@abc.com", { success = true }, {})
        assertTrue(success)

        val state = viewModel.uiState.value as ClientProfileUiState.Success
        assertEquals("ABC Studio Updated", state.profile.summary.companyName)
        assertEquals("+199988877", state.profile.summary.phone)
        assertEquals("updated@abc.com", state.profile.summary.email)

        collectJob.cancel()
    }

    @Test
    fun deleteClient_deletesClientSuccessfully() = runTest {
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        var success = false
        viewModel.deleteClient({ success = true }, {})
        assertTrue(success)

        collectJob.cancel()
    }
}
