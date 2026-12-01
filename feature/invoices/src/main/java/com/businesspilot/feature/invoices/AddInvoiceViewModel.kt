package com.businesspilot.feature.invoices

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.businesspilot.domain.model.NewInvoiceInput
import com.businesspilot.domain.model.UserProfile
import com.businesspilot.domain.repository.ClientRepository
import com.businesspilot.domain.repository.FakeClientRepository
import com.businesspilot.domain.repository.FakeInvoiceRepository
import com.businesspilot.domain.repository.InvoiceRepository
import com.businesspilot.domain.repository.ReminderRepository
import com.businesspilot.domain.repository.SettingsRepository
import com.businesspilot.domain.repository.UserProfileRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AddInvoiceViewModel(
    private val invoiceRepository: InvoiceRepository = FakeInvoiceRepository(),
    private val clientRepository: ClientRepository = FakeClientRepository(),
    private val settingsRepository: SettingsRepository? = null,
    private val userProfileRepository: UserProfileRepository? = null,
    private val reminderRepository: ReminderRepository? = null,
    private val initialClientId: String? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddInvoiceUiState())
    val uiState: StateFlow<AddInvoiceUiState> = _uiState.asStateFlow()

    init {
        loadClients()
        loadDefaultCurrency()
        loadNextInvoiceNumber()
        observeProfileLive()
    }

    private fun observeProfileLive() {
        if (userProfileRepository != null) {
            viewModelScope.launch {
                userProfileRepository.observeProfile().collect { profile ->
                    val details = profile?.paymentDetails?.trim().orEmpty()
                    _uiState.update { current ->
                        val updated = current.copy(userPaymentDetails = details)
                        if (updated.isSavedSuccess) {
                            updated.copy(createdInvoiceMessage = buildCreatedInvoiceMessage(updated, profile))
                        } else {
                            updated
                        }
                    }
                }
            }
        }
    }

    private fun loadNextInvoiceNumber() {
        viewModelScope.launch {
            val nextNum = invoiceRepository.getNextInvoiceNumber()
            val isUsed = invoiceRepository.isInvoiceNumberUsed(nextNum)
            _uiState.update {
                it.copy(
                    invoiceNumber = nextNum,
                    invoiceNumberError = if (isUsed) "Invoice number already exists" else null
                )
            }
        }
    }

    private fun parseSymbol(currency: String): String {
        val upper = currency.uppercase()
        return when {
            upper.contains("INR") || upper.contains("₹") -> "₹"
            upper.contains("GBP") || upper.contains("£") -> "£"
            upper.contains("EUR") || upper.contains("€") -> "€"
            upper.contains("USD") || upper.contains("$") -> "$"
            else -> "$"
        }
    }

    private fun loadDefaultCurrency() {
        if (userProfileRepository != null) {
            viewModelScope.launch {
                userProfileRepository.observeProfile().collect { profile ->
                    val currency = profile?.defaultCurrency?.ifBlank { "USD" } ?: "USD"
                    val symbol = parseSymbol(currency)
                    _uiState.update { it.copy(currency = currency, currencySymbol = symbol) }
                }
            }
        } else if (settingsRepository != null) {
            viewModelScope.launch {
                val settings = settingsRepository.observeSettings().firstOrNull()
                if (settings != null) {
                    val raw = settings.defaultCurrencySymbol.uppercase()
                    val code = when {
                        raw.contains("INR") || raw.contains("₹") -> "INR"
                        raw.contains("GBP") || raw.contains("£") -> "GBP"
                        raw.contains("EUR") || raw.contains("€") -> "EUR"
                        raw.contains("USD") || raw.contains("$") -> "USD"
                        raw.length == 3 -> raw
                        else -> "USD"
                    }
                    val symbol = parseSymbol(code)
                    _uiState.update { it.copy(currency = code, currencySymbol = symbol) }
                }
            }
        }
    }

    private fun loadClients() {
        viewModelScope.launch {
            clientRepository.observeClients()
                .catch { /* ignore */ }
                .collect { clientsList ->
                    _uiState.update { currentState ->
                        if (clientsList.isEmpty()) {
                            currentState.copy(
                                clients = emptyList(),
                                selectedClientId = "NEW_CLIENT",
                                isNewClient = true
                            )
                        } else {
                            val targetClient = if (!initialClientId.isNullOrBlank()) {
                                clientsList.find { it.clientId == initialClientId }
                            } else null

                            val defaultClient = targetClient ?: clientsList.firstOrNull()
                            if (defaultClient != null && (currentState.selectedClientId == null || !initialClientId.isNullOrBlank()) && !currentState.isNewClient) {
                                currentState.copy(
                                    clients = clientsList,
                                    selectedClientId = defaultClient.clientId,
                                    isNewClient = false,
                                    clientName = defaultClient.companyName,
                                    clientEmail = defaultClient.email,
                                    clientPhone = defaultClient.phone
                                )
                            } else {
                                currentState.copy(clients = clientsList)
                            }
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
                    clientEmail = "",
                    clientPhone = "",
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
                        clientEmail = selected.email,
                        clientPhone = selected.phone,
                        clientNameError = null,
                        clientEmailError = null
                    )
                }
            }
        }
    }

    fun onUserMessageShown() {
        _uiState.update { it.copy(userMessage = null) }
    }

    private fun isPhoneMatch(phone1: String, phone2: String): Boolean {
        val digits1 = phone1.filter { it.isDigit() }
        val digits2 = phone2.filter { it.isDigit() }
        if (digits1.isEmpty() || digits2.isEmpty()) return false
        if (digits1 == digits2) return true
        if (digits1.length >= 10 && digits2.length >= 10 && digits1.takeLast(10) == digits2.takeLast(10)) {
            return true
        }
        return false
    }

    fun onContactPicked(name: String, normalizedPhone: String) {
        val clientsList = _uiState.value.clients
        val match = clientsList.find { client ->
            client.phone.isNotBlank() && isPhoneMatch(client.phone, normalizedPhone)
        }

        if (match != null) {
            _uiState.update {
                it.copy(
                    selectedClientId = match.clientId,
                    isNewClient = false,
                    clientName = match.companyName,
                    clientPhone = match.phone,
                    clientEmail = match.email,
                    clientNameError = null,
                    clientEmailError = null,
                    userMessage = "Selected existing client: ${match.companyName}"
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    selectedClientId = "NEW_CLIENT",
                    isNewClient = true,
                    clientName = name,
                    clientPhone = normalizedPhone,
                    clientEmail = "",
                    clientNameError = null,
                    clientEmailError = null
                )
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

    fun onClientPhoneChanged(phone: String) {
        _uiState.update { it.copy(clientPhone = phone) }
    }

    fun onClientEmailChanged(email: String) {
        _uiState.update {
            it.copy(
                clientEmail = email,
                clientEmailError = if (email.isNotBlank() && !email.contains("@")) "Enter a valid email address" else null
            )
        }
    }

    fun onInvoiceNumberChanged(number: String) {
        _uiState.update { it.copy(invoiceNumber = number) }
        viewModelScope.launch {
            val isUsed = invoiceRepository.isInvoiceNumberUsed(number)
            _uiState.update {
                it.copy(
                    invoiceNumberError = when {
                        number.isBlank() -> "Invoice number is required"
                        isUsed -> "Invoice number already exists"
                        else -> null
                    }
                )
            }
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

    fun onCurrencySelected(currency: String) {
        val symbol = parseSymbol(currency)
        _uiState.update { it.copy(currency = currency, currencySymbol = symbol) }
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

        val isCreatingNewClient = state.isNewClient || state.selectedClientId.isNullOrBlank() || state.selectedClientId == "NEW_CLIENT"

        if (isCreatingNewClient) {
            if (state.clientName.isBlank()) clientNameErr = "Company name is required"
            if (state.clientEmail.isNotBlank() && !state.clientEmail.contains("@")) clientEmailErr = "Enter a valid email address"
        }

        viewModelScope.launch {
            val isUsed = invoiceRepository.isInvoiceNumberUsed(state.invoiceNumber)
            val finalInvoiceNumErr = when {
                invoiceNumErr != null -> invoiceNumErr
                isUsed -> "Invoice number already exists"
                else -> null
            }

            if (clientNameErr != null || clientEmailErr != null || finalInvoiceNumErr != null || amountErr != null || dueDateErr != null) {
                _uiState.update {
                    it.copy(
                        clientNameError = clientNameErr,
                        clientEmailError = clientEmailErr,
                        invoiceNumberError = finalInvoiceNumErr,
                        amountError = amountErr,
                        dueDateError = dueDateErr
                    )
                }
                return@launch
            }

            _uiState.update { it.copy(isSaving = true) }
            val input = NewInvoiceInput(
                invoiceNumber = state.invoiceNumber,
                clientId = if (isCreatingNewClient) null else state.selectedClientId,
                clientName = state.clientName,
                clientContactName = "",
                clientEmail = state.clientEmail,
                clientPhone = state.clientPhone,
                amount = doubleAmount!!,
                currency = state.currency,
                dueDateEpochMillis = state.dueDateEpochMillis!!,
                notes = state.notes
            )

            val result = invoiceRepository.addInvoice(input)
            result.fold(
                onSuccess = { createdNum ->
                    viewModelScope.launch {
                        val profile = userProfileRepository?.observeProfile()?.firstOrNull()
                        _uiState.update { current ->
                            val updated = current.copy(
                                isSaving = false,
                                isSavedSuccess = true,
                                createdInvoiceNumber = createdNum
                            )
                            updated.copy(createdInvoiceMessage = buildCreatedInvoiceMessage(updated, profile))
                        }
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            invoiceNumberError = error.message ?: "Failed to save invoice."
                        )
                    }
                }
            )
        }
    }

    private fun buildCreatedInvoiceMessage(state: AddInvoiceUiState, profile: UserProfile?): String {
        val clientName = if (state.isNewClient) state.clientName.ifBlank { "Client" } else state.clients.find { it.clientId == state.selectedClientId }?.companyName ?: "Client"
        val createdNum = state.createdInvoiceNumber ?: state.invoiceNumber
        val paymentDetails = profile?.paymentDetails?.trim().orEmpty().ifBlank { state.userPaymentDetails.trim() }
        val paymentBlock = if (paymentDetails.isNotBlank()) "\n\nPayment Details:\n$paymentDetails" else ""
        val senderName = profile?.fullName?.ifBlank { "Your Accounts Team" } ?: "Your Accounts Team"
        val businessName = profile?.businessName?.trim().orEmpty()

        val signOff = if (senderName.isNotBlank()) {
            "\n\nBest regards,\n$senderName${if (businessName.isNotBlank()) "\n$businessName" else ""}"
        } else ""

        return "Hi $clientName,\n\nA new invoice $createdNum for ${state.currencySymbol}${state.amountInput} has been created, due on ${state.dueDateFormatted}.$paymentBlock$signOff"
    }

    class Factory(
        private val invoiceRepository: InvoiceRepository = FakeInvoiceRepository(),
        private val clientRepository: ClientRepository = FakeClientRepository(),
        private val settingsRepository: SettingsRepository? = null,
        private val userProfileRepository: UserProfileRepository? = null,
        private val reminderRepository: ReminderRepository? = null,
        private val initialClientId: String? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AddInvoiceViewModel(
                invoiceRepository,
                clientRepository,
                settingsRepository,
                userProfileRepository,
                reminderRepository,
                initialClientId
            ) as T
        }
    }
}
