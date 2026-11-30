package com.businesspilot.feature.reminder

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.businesspilot.domain.model.GeneratedReminder
import com.businesspilot.domain.model.InvoiceDetail
import com.businesspilot.domain.model.ReminderTone
import com.businesspilot.domain.repository.FakeReminderRepository
import com.businesspilot.domain.repository.ReminderRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ReminderAssistantViewModel(
    private val invoiceId: String = "104",
    private val repository: ReminderRepository = FakeReminderRepository()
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
                                editedBody = reminder.body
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
                    // Save edit
                    val updatedReminder = currentState.generatedReminder.copy(
                        body = currentState.editedBody,
                        isEdited = true
                    )
                    currentState.copy(
                        isEditing = false,
                        generatedReminder = updatedReminder
                    )
                } else {
                    // Start editing
                    currentState.copy(
                        isEditing = true,
                        editedBody = currentState.generatedReminder.body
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
                val finalMessage = if (currentState.isEditing) currentState.editedBody else currentState.generatedReminder.body
                val result = repository.markReminderAsSent(invoiceId, currentState.selectedTone, finalMessage)
                if (result.isSuccess) {
                    _uiState.update {
                        currentState.copy(userMessage = "Reminder marked as sent!")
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
            repository.observeInvoiceDetail(id)
                .catch { throwable ->
                    _uiState.value = ReminderAssistantUiState.Error(throwable.message ?: "Failed to load invoice details.")
                }
                .collect { invoiceDetail ->
                    val reminderResult = repository.generateReminder(id, initialTone)
                    reminderResult.fold(
                        onSuccess = { reminder ->
                            _uiState.value = ReminderAssistantUiState.Success(
                                invoiceDetail = invoiceDetail,
                                selectedTone = initialTone,
                                generatedReminder = reminder,
                                editedBody = reminder.body
                            )
                        },
                        onFailure = { throwable ->
                            _uiState.value = ReminderAssistantUiState.Error(throwable.message ?: "Failed to generate reminder.")
                        }
                    )
                }
        }
    }

    class Factory(
        private val invoiceId: String,
        private val repository: ReminderRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ReminderAssistantViewModel(invoiceId, repository) as T
        }
    }
}
