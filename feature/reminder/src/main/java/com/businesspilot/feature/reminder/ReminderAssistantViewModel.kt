package com.businesspilot.feature.reminder

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.businesspilot.domain.model.GeneratedReminder
import com.businesspilot.domain.model.InvoiceDetail
import com.businesspilot.domain.model.ReminderTone
import com.businesspilot.domain.repository.FakeReminderRepository
import com.businesspilot.domain.repository.FakeUserProfileRepository
import com.businesspilot.domain.repository.ReminderRepository
import com.businesspilot.domain.repository.UserProfileRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ReminderAssistantViewModel(
    private val invoiceId: String = "104",
    private val repository: ReminderRepository = FakeReminderRepository(),
    private val userProfileRepository: UserProfileRepository = FakeUserProfileRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow<ReminderAssistantUiState>(ReminderAssistantUiState.Loading)
    val uiState: StateFlow<ReminderAssistantUiState> = _uiState.asStateFlow()

    init {
        loadInvoiceAndReminder(invoiceId, ReminderTone.PROFESSIONAL)
    }

    fun selectTone(tone: ReminderTone) {
        val currentState = _uiState.value
        if (currentState is ReminderAssistantUiState.Success) {
            if (currentState.selectedTone == tone && !currentState.isRegenerating) return
            viewModelScope.launch {
                _uiState.update { currentState.copy(selectedTone = tone, isRegenerating = true, isEditing = false) }
                val result = repository.generateReminder(invoiceId, tone)
                result.fold(
                    onSuccess = { reminder ->
                        _uiState.update {
                            currentState.copy(
                                selectedTone = tone,
                                generatedReminder = reminder,
                                isRegenerating = false,
                                isEditing = false,
                                editedBody = reminder.message
                            )
                        }
                    },
                    onFailure = { error ->
                        _uiState.update { currentState.copy(isRegenerating = false) }
                    }
                )
            }
        }
    }

    fun regenerateReminder() {
        val currentState = _uiState.value
        if (currentState is ReminderAssistantUiState.Success) {
            selectTone(currentState.selectedTone)
        }
    }

    fun toggleEditMode() {
        _uiState.update { currentState ->
            if (currentState is ReminderAssistantUiState.Success) {
                if (currentState.isEditing) {
                    val updatedReminder = currentState.generatedReminder.copy(
                        message = currentState.editedBody,
                        isEdited = true
                    )
                    currentState.copy(
                        isEditing = false,
                        generatedReminder = updatedReminder
                    )
                } else {
                    currentState.copy(
                        isEditing = true,
                        editedBody = currentState.generatedReminder.message
                    )
                }
            } else {
                currentState
            }
        }
    }

    fun updateEditedBody(newBody: String) {
        _uiState.update { currentState ->
            if (currentState is ReminderAssistantUiState.Success) {
                currentState.copy(editedBody = newBody)
            } else {
                currentState
            }
        }
    }

    fun markAsSent() {
        val currentState = _uiState.value
        if (currentState is ReminderAssistantUiState.Success) {
            viewModelScope.launch {
                val finalMessage = if (currentState.isEditing) currentState.editedBody else currentState.generatedReminder.message
                val result = repository.markReminderAsSent(invoiceId, currentState.selectedTone, finalMessage)
                if (result.isSuccess) {
                    _uiState.update {
                        currentState.copy(userMessage = "Reminder marked as sent!")
                    }
                }
            }
        }
    }

    fun markAsPaid(isPaid: Boolean) {
        val currentState = _uiState.value
        if (currentState is ReminderAssistantUiState.Success) {
            viewModelScope.launch {
                val result = repository.updateInvoiceStatus(invoiceId, isPaid)
                if (result.isSuccess) {
                    val msg = if (isPaid) "Invoice marked as paid" else "Invoice marked as unpaid"
                    _uiState.update {
                        currentState.copy(userMessage = msg)
                    }
                }
            }
        }
    }

    fun clearUserMessage() {
        _uiState.update { currentState ->
            if (currentState is ReminderAssistantUiState.Success) {
                currentState.copy(userMessage = null)
            } else {
                currentState
            }
        }
    }

    private fun loadInvoiceAndReminder(id: String, initialTone: ReminderTone) {
        viewModelScope.launch {
            _uiState.value = ReminderAssistantUiState.Loading

            combine(
                repository.observeInvoiceDetail(id),
                repository.observeCommunicationHistory(id),
                userProfileRepository.observeProfile()
            ) { detail, history, _ ->
                Pair(detail, history)
            }
            .catch { throwable ->
                _uiState.value = ReminderAssistantUiState.Error(throwable.message ?: "Failed to load invoice details.")
            }
            .collect { (invoiceDetail, history) ->
                val currentState = _uiState.value
                val activeTone = if (currentState is ReminderAssistantUiState.Success) currentState.selectedTone else initialTone
                val isEditing = (currentState is ReminderAssistantUiState.Success) && currentState.isEditing

                if (!isEditing) {
                    val reminderResult = repository.generateReminder(id, activeTone)
                    reminderResult.fold(
                        onSuccess = { reminder ->
                            _uiState.value = ReminderAssistantUiState.Success(
                                invoiceDetail = invoiceDetail,
                                selectedTone = activeTone,
                                generatedReminder = reminder,
                                editedBody = reminder.message,
                                history = history
                            )
                        },
                        onFailure = { throwable ->
                            if (_uiState.value !is ReminderAssistantUiState.Success) {
                                _uiState.value = ReminderAssistantUiState.Error(throwable.message ?: "Failed to generate reminder.")
                            }
                        }
                    )
                } else if (currentState is ReminderAssistantUiState.Success) {
                    _uiState.value = currentState.copy(
                        invoiceDetail = invoiceDetail,
                        history = history
                    )
                }
            }
        }
    }

    class Factory(
        private val invoiceId: String,
        private val repository: ReminderRepository,
        private val userProfileRepository: UserProfileRepository = FakeUserProfileRepository()
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ReminderAssistantViewModel(invoiceId, repository, userProfileRepository) as T
        }
    }
}
