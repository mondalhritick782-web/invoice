package com.businesspilot.feature.invoices

import com.businesspilot.domain.repository.FakeClientRepository
import com.businesspilot.domain.repository.FakeInvoiceRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AddInvoiceViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var invoiceRepo: FakeInvoiceRepository
    private lateinit var clientRepo: FakeClientRepository
    private lateinit var viewModel: AddInvoiceViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        invoiceRepo = FakeInvoiceRepository()
        clientRepo = FakeClientRepository()
        viewModel = AddInvoiceViewModel(invoiceRepo, clientRepo)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun selectExistingClient_prefillsClientFields() = runTest {
        viewModel.onClientSelected("client_abc")
        val state = viewModel.uiState.value

        assertFalse(state.isNewClient)
        assertEquals("client_abc", state.selectedClientId)
        assertEquals("ABC Studio", state.clientName)
        assertEquals("John", state.clientContactName)
        assertEquals("john@example.com", state.clientEmail)
    }

    @Test
    fun selectNewClient_clearsClientFieldsAndSetsIsNewClient() = runTest {
        viewModel.onClientSelected("NEW_CLIENT")
        val state = viewModel.uiState.value

        assertTrue(state.isNewClient)
        assertEquals("NEW_CLIENT", state.selectedClientId)
        assertEquals("", state.clientName)
        assertEquals("", state.clientContactName)
        assertEquals("", state.clientEmail)
    }

    @Test
    fun validationErrors_whenSavingEmptyFields() = runTest {
        viewModel.onClientSelected("NEW_CLIENT")
        viewModel.saveInvoice()

        val state = viewModel.uiState.value
        assertNotNull(state.clientNameError)
        assertNotNull(state.clientEmailError)
        assertNotNull(state.amountError)
        assertNotNull(state.dueDateError)
        assertFalse(state.isSavedSuccess)
    }

    @Test
    fun saveInvoice_successWithValidData() = runTest {
        viewModel.onClientSelected("client_abc")
        viewModel.onInvoiceNumberChanged("#115")
        viewModel.onAmountChanged("1500")
        viewModel.onDueDateSelected(1700000000000L, "20 Dec 2026")

        viewModel.saveInvoice()

        val state = viewModel.uiState.value
        assertNull(state.clientNameError)
        assertNull(state.amountError)
        assertNull(state.dueDateError)
        assertTrue(state.isSavedSuccess)
        assertEquals("Invoice #115", state.createdInvoiceNumber)
    }
}
