package com.businesspilot.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.businesspilot.domain.model.ReminderTone
import com.businesspilot.domain.model.UserSettings
import com.businesspilot.domain.repository.FakeSettingsRepository
import com.businesspilot.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val repository: SettingsRepository = FakeSettingsRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private var originalSettings: UserSettings? = null

    init {
        loadSettings()
    }

    private fun loadSettings() {
        viewModelScope.launch {
            repository.observeSettings()
                .catch { error ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = error.message) }
                }
                .collect { settings ->
                    originalSettings = settings
                    _uiState.update {
                        it.copy(
                            businessName = settings.businessName,
                            senderName = settings.senderName,
                            senderEmail = settings.senderEmail,
                            defaultCurrencySymbol = settings.defaultCurrencySymbol,
                            defaultReminderTone = settings.defaultReminderTone,
                            autoAttachSignature = settings.autoAttachSignature,
                            overdueNotificationEnabled = settings.overdueNotificationEnabled,
                            isLoading = false,
                            hasUnsavedChanges = false
                        )
                    }
                }
        }
    }

    fun onBusinessNameChanged(name: String) {
        _uiState.update {
            val updated = it.copy(businessName = name)
            updated.copy(hasUnsavedChanges = checkHasUnsavedChanges(updated))
        }
    }

    fun onSenderNameChanged(name: String) {
        _uiState.update {
            val updated = it.copy(senderName = name)
            updated.copy(hasUnsavedChanges = checkHasUnsavedChanges(updated))
        }
    }

    fun onSenderEmailChanged(email: String) {
        _uiState.update {
            val updated = it.copy(senderEmail = email)
            updated.copy(hasUnsavedChanges = checkHasUnsavedChanges(updated))
        }
    }

    fun onCurrencySelected(symbol: String) {
        _uiState.update {
            val updated = it.copy(defaultCurrencySymbol = symbol)
            updated.copy(hasUnsavedChanges = checkHasUnsavedChanges(updated))
        }
    }

    fun onReminderToneSelected(tone: ReminderTone) {
        _uiState.update {
            val updated = it.copy(defaultReminderTone = tone)
            updated.copy(hasUnsavedChanges = checkHasUnsavedChanges(updated))
        }
    }

    fun onAutoAttachSignatureToggled(enabled: Boolean) {
        _uiState.update {
            val updated = it.copy(autoAttachSignature = enabled)
            updated.copy(hasUnsavedChanges = checkHasUnsavedChanges(updated))
        }
    }

    fun onOverdueNotificationToggled(enabled: Boolean) {
        _uiState.update {
            val updated = it.copy(overdueNotificationEnabled = enabled)
            updated.copy(hasUnsavedChanges = checkHasUnsavedChanges(updated))
        }
    }

    fun saveSettings() {
        val state = _uiState.value
        val newSettings = UserSettings(
            businessName = state.businessName,
            senderName = state.senderName,
            senderEmail = state.senderEmail,
            defaultCurrencySymbol = state.defaultCurrencySymbol,
            defaultReminderTone = state.defaultReminderTone,
            autoAttachSignature = state.autoAttachSignature,
            overdueNotificationEnabled = state.overdueNotificationEnabled
        )

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            val result = repository.updateSettings(newSettings)
            result.fold(
                onSuccess = {
                    originalSettings = newSettings
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            hasUnsavedChanges = false,
                            userMessage = "Settings saved"
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = error.message ?: "Failed to save settings."
                        )
                    }
                }
            )
        }
    }

    fun clearUserMessage() {
        _uiState.update { it.copy(userMessage = null) }
    }

    private fun checkHasUnsavedChanges(currentState: SettingsUiState): Boolean {
        val orig = originalSettings ?: return false
        return currentState.businessName != orig.businessName ||
                currentState.senderName != orig.senderName ||
                currentState.senderEmail != orig.senderEmail ||
                currentState.defaultCurrencySymbol != orig.defaultCurrencySymbol ||
                currentState.defaultReminderTone != orig.defaultReminderTone ||
                currentState.autoAttachSignature != orig.autoAttachSignature ||
                currentState.overdueNotificationEnabled != orig.overdueNotificationEnabled
    }

    class Factory(
        private val repository: SettingsRepository = FakeSettingsRepository()
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(repository) as T
        }
    }
}
