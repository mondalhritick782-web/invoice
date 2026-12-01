package com.businesspilot.feature.clients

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
class ClientsListViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var repository: FakeClientRepository
    private lateinit var viewModel: ClientsListViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        repository = FakeClientRepository()
        viewModel = ClientsListViewModel(repository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun uiState_loadsAllClients() = runTest {
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        val state = viewModel.uiState.value
        assertTrue(state is ClientsListUiState.Success)
        val successState = state as ClientsListUiState.Success
        assertEquals(2, successState.clients.size)
        assertEquals("ABC Studio", successState.clients[0].companyName)

        collectJob.cancel()
    }

    @Test
    fun searchByCompanyName_phone_orEmail_filtersCorrectly() = runTest {
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        viewModel.onSearchQueryChanged("   abc   ")
        val state = viewModel.uiState.value
        assertTrue(state is ClientsListUiState.Success)
        val successState = state as ClientsListUiState.Success
        assertEquals(1, successState.clients.size)
        assertEquals("ABC Studio", successState.clients.first().companyName)

        viewModel.onSearchQueryChanged("5550198")
        val phoneMatch = viewModel.uiState.value as ClientsListUiState.Success
        assertEquals(1, phoneMatch.clients.size)
        assertEquals("Pixel Labs", phoneMatch.clients.first().companyName)

        viewModel.onSearchQueryChanged("nonexistent")
        val emptyMatch = viewModel.uiState.value
        assertTrue(emptyMatch is ClientsListUiState.EmptyFilterResult)

        collectJob.cancel()
    }

    @Test
    fun addClient_addsClientToRepository() = runTest {
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        var success = false
        viewModel.addClient("New Corp", "+12345", "new@corp.com", { success = true }, {})
        assertTrue(success)

        viewModel.onSearchQueryChanged("New Corp")
        val state = viewModel.uiState.value as ClientsListUiState.Success
        assertEquals(1, state.clients.size)
        assertEquals("New Corp", state.clients.first().companyName)

        collectJob.cancel()
    }
}
