package com.businesspilot.feature.invoices

import com.businesspilot.domain.model.UserProfile
import com.businesspilot.domain.repository.FakeClientRepository
import com.businesspilot.domain.repository.FakeInvoiceRepository
import com.businesspilot.domain.repository.FakeUserProfileRepository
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
    private lateinit var userProfileRepo: FakeUserProfileRepository
    private lateinit var viewModel: AddInvoiceViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        invoiceRepo = FakeInvoiceRepository()
        clientRepo = FakeClientRepository()
        userProfileRepo = FakeUserProfileRepository(
            UserProfile(
                id = "user1",
                fullName = "Alice Smith",
                businessName = "ABC Studio",
                paymentDetails = "UPI: business@okaxis"
            )
        )
        viewModel = AddInvoiceViewModel(
            invoiceRepository = invoiceRepo,
            clientRepository = clientRepo,
            userProfileRepository = userProfileRepo
        )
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
        assertEquals("john@example.com", state.clientEmail)
    }

    @Test
    fun selectNewClient_clearsClientFieldsAndSetsIsNewClient() = runTest {
        viewModel.onClientSelected("NEW_CLIENT")
        val state = viewModel.uiState.value

        assertTrue(state.isNewClient)
        assertEquals("NEW_CLIENT", state.selectedClientId)
        assertEquals("", state.clientName)
        assertEquals("", state.clientEmail)
    }

    @Test
    fun validationErrors_whenSavingEmptyFields() = runTest {
        viewModel.onClientSelected("NEW_CLIENT")
        viewModel.saveInvoice()

        val state = viewModel.uiState.value
        assertNotNull(state.clientNameError)
        assertNotNull(state.amountError)
        assertNotNull(state.dueDateError)
        assertFalse(state.isSavedSuccess)
    }

    @Test
    fun saveInvoice_successWithValidDataAndIncludesPaymentDetailsInMessage() = runTest {
        viewModel.onClientSelected("client_abc")
        viewModel.onInvoiceNumberChanged("Invoice #115")
        viewModel.onAmountChanged("1500")
        viewModel.onDueDateSelected(1700000000000L, "20 Dec 2026")

        viewModel.saveInvoice()

        val state = viewModel.uiState.value
        assertNull(state.clientNameError)
        assertNull(state.amountError)
        assertNull(state.dueDateError)
        assertTrue(state.isSavedSuccess)
        assertEquals("Invoice #115", state.createdInvoiceNumber)

        val createdMsg = state.createdInvoiceMessage
        assertNotNull(createdMsg)
        assertTrue(createdMsg!!.contains("Payment Details:"))
        assertTrue(createdMsg.contains("UPI: business@okaxis"))
    }

    @Test
    fun duplicateInvoiceNumber_blocked() = runTest {
        viewModel.onInvoiceNumberChanged("Invoice #104") // already in FakeInvoiceRepository
        val state = viewModel.uiState.value
        assertNotNull(state.invoiceNumberError)
        assertEquals("Invoice number already exists", state.invoiceNumberError)
    }

    @Test
    fun onContactPicked_matchesExistingClientByPhone_andSelectsIt() = runTest {
        clientRepo.addClient("Acme Corp", "9876543210", "acme@example.com")

        viewModel.onContactPicked("John Picked", "+91 98765-43210")
        val state = viewModel.uiState.value

        assertFalse(state.isNewClient)
        assertEquals("Acme Corp", state.clientName)
        assertEquals("9876543210", state.clientPhone)
        assertEquals("acme@example.com", state.clientEmail)
        assertEquals("Selected existing client: Acme Corp", state.userMessage)
    }

    @Test
    fun onContactPicked_noMatch_switchesToNewClientWithPrefilledData() = runTest {
        viewModel.onContactPicked("New Contact", "+15551234567")
        val state = viewModel.uiState.value

        assertTrue(state.isNewClient)
        assertEquals("NEW_CLIENT", state.selectedClientId)
        assertEquals("New Contact", state.clientName)
        assertEquals("+15551234567", state.clientPhone)
        assertEquals("", state.clientEmail)
        assertNull(state.clientNameError)
    }
}