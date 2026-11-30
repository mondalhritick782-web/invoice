package com.businesspilot.feature.invoices

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.businesspilot.domain.model.NewInvoiceInput
import com.businesspilot.domain.repository.ClientRepository
import com.businesspilot.domain.repository.FakeClientRepository
import com.businesspilot.domain.repository.FakeInvoiceRepository
import com.businesspilot.domain.repository.InvoiceRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AddInvoiceViewModel(
    private val invoiceRepository: InvoiceRepository = FakeInvoiceRepository(),
    private val clientRepository: ClientRepository = FakeClientRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddInvoiceUiState())
    val uiState: StateFlow<AddInvoiceUiState> = _uiState.asStateFlow()

    init {
        loadClients()
    }

    private fun loadClients() {
        viewModelScope.launch {
            clientRepository.observeClients()
                .catch { /* ignore */ }
                .collect { clientsList ->
                    _uiState.update { currentState ->
                        val defaultClient = clientsList.firstOrNull()
                        if (defaultClient != null && currentState.selectedClientId == null && !currentState.isNewClient) {
                            currentState.copy(
                                clients = clientsList,
                                selectedClientId = defaultClient.clientId,
                                clientName = defaultClient.companyName,
                                clientContactName = defaultClient.contactPerson,
                                clientEmail = defaultClient.email
                            )
                        } else {
                            currentState.copy(clients = clientsList)
                        }
                    }
                }
        }
    }

    fun onClientSelected(clientId: String) {
        if (clientId == "NEW_CLIENT") {
            _uiState.update {
                it.copy(
                    selectedClientId = "NEW_CLIENT",
                    isNewClient = true,
                    clientName = "",
                    clientContactName = "",
                    clientEmail = "",
                    clientNameError = null,
                    clientEmailError = null
                )
            }
        } else {
            val selected = _uiState.value.clients.find { it.clientId == clientId }
            if (selected != null) {
                _uiState.update {
                    it.copy(
                        selectedClientId = clientId,
                        isNewClient = false,
                        clientName = selected.companyName,
                        clientContactName = selected.contactPerson,
                        clientEmail = selected.email,
                        clientNameError = null,
                        clientEmailError = null
                    )
                }
            }
        }
    }

    fun onClientNameChanged(name: String) {
        _uiState.update {
            it.copy(
                clientName = name,
                clientNameError = if (name.isBlank()) "Company name is required" else null
            )
        }
    }

    fun onClientContactNameChanged(contact: String) {
        _uiState.update { it.copy(clientContactName = contact) }
    }

    fun onClientEmailChanged(email: String) {
        _uiState.update {
            it.copy(
                clientEmail = email,
                clientEmailError = if (!email.contains("@")) "Enter a valid email address" else null
            )
        }
    }

    fun onInvoiceNumberChanged(number: String) {
        _uiState.update {
            it.copy(
                invoiceNumber = number,
                invoiceNumberError = if (number.isBlank()) "Invoice number is required" else null
            )
        }
    }

    fun onAmountChanged(amount: String) {
        val validNumber = amount.isEmpty() || amount.matches(Regex("^\\d*\\.?\\d*$"))
        if (validNumber) {
            val doubleVal = amount.toDoubleOrNull()
            _uiState.update {
                it.copy(
                    amountInput = amount,
                    amountError = if (doubleVal == null || doubleVal <= 0.0) "Amount must be greater than 0" else null
                )
            }
        }
    }

    fun onDueDateSelected(epochMillis: Long, formattedDate: String) {
        _uiState.update {
            it.copy(
                dueDateEpochMillis = epochMillis,
                dueDateFormatted = formattedDate,
                dueDateError = null
            )
        }
    }

    fun onNotesChanged(notes: String) {
        _uiState.update { it.copy(notes = notes) }
    }

    fun saveInvoice() {
        val state = _uiState.value

        var clientNameErr: String? = null
        var clientEmailErr: String? = null
        val invoiceNumErr = if (state.invoiceNumber.isBlank()) "Invoice number is required" else null
        val doubleAmount = state.amountInput.toDoubleOrNull()
        val amountErr = if (doubleAmount == null || doubleAmount <= 0.0) "Amount must be greater than 0" else null
        val dueDateErr = if (state.dueDateEpochMillis == null) "Select a due date" else null

        if (state.isNewClient) {
            if (state.clientName.isBlank()) clientNameErr = "Company name is required"
            if (!state.clientEmail.contains("@")) clientEmailErr = "Enter a valid email address"
        }

        if (clientNameErr != null || clientEmailErr != null || invoiceNumErr != null || amountErr != null || dueDateErr != null) {
            _uiState.update {
                it.copy(
                    clientNameError = clientNameErr,
                    clientEmailError = clientEmailErr,
                    invoiceNumberError = invoiceNumErr,
                    amountError = amountErr,
                    dueDateError = dueDateErr
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            val input = NewInvoiceInput(
                invoiceNumber = state.invoiceNumber,
                clientId = if (state.isNewClient) null else state.selectedClientId,
                clientName = state.clientName,
                clientContactName = state.clientContactName,
                clientEmail = state.clientEmail,
                amount = doubleAmount!!,
                dueDateEpochMillis = state.dueDateEpochMillis!!,
                notes = state.notes
            )

            val result = invoiceRepository.addInvoice(input)
            result.fold(
                onSuccess = { createdNum ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            isSavedSuccess = true,
                            createdInvoiceNumber = createdNum
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = error.message ?: "Failed to save invoice."
                        )
                    }
                }
            )
        }
    }

    class Factory(
        private val invoiceRepository: InvoiceRepository = FakeInvoiceRepository(),
        private val clientRepository: ClientRepository = FakeClientRepository()
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AddInvoiceViewModel(invoiceRepository, clientRepository) as T
        }
    }
}
