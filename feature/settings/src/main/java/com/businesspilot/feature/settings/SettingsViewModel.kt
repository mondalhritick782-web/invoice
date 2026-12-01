package com.businesspilot.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.businesspilot.domain.model.AuthState
import com.businesspilot.domain.model.ReminderTone
import com.businesspilot.domain.model.UserProfile
import com.businesspilot.domain.model.UserSettings
import com.businesspilot.domain.repository.AuthRepository
import com.businesspilot.domain.repository.FakeAuthRepository
import com.businesspilot.domain.repository.FakeSettingsRepository
import com.businesspilot.domain.repository.FakeSyncRepository
import com.businesspilot.domain.repository.FakeUserProfileRepository
import com.businesspilot.domain.repository.SettingsRepository
import com.businesspilot.domain.repository.SyncRepository
import com.businesspilot.domain.repository.UserProfileRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SettingsViewModel(
    private val repository: SettingsRepository = FakeSettingsRepository(),
    private val userProfileRepository: UserProfileRepository = FakeUserProfileRepository(),
    private val authRepository: AuthRepository = FakeAuthRepository(),
    private val syncRepository: SyncRepository = FakeSyncRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private var originalBusinessName: String = ""
    private var originalSenderName: String = ""
    private var originalSenderEmail: String = ""
    private var originalPaymentDetails: String = ""
    private var originalCurrencySymbol: String = ""
    private var originalReminderTone: ReminderTone = ReminderTone.PROFESSIONAL
    private var originalAutoAttachSignature: Boolean = true
    private var originalOverdueNotificationEnabled: Boolean = true

    private var authenticatedUserEmail: String? = null
    private val syncDateFormat = SimpleDateFormat("MMM dd, HH:mm", Locale.US)

    init {
        loadSettingsAndProfile()
        observeAuthState()
        observeSyncState()
    }

    private fun observeSyncState() {
        viewModelScope.launch {
            syncRepository.isSyncing.collect { syncing ->
                _uiState.update { it.copy(isSyncing = syncing) }
            }
        }
        viewModelScope.launch {
            syncRepository.lastSyncedEpochMillis.collect { millis ->
                val text = if (millis != null) {
                    "Last synced: ${syncDateFormat.format(Date(millis))}"
                } else null
                _uiState.update { it.copy(lastSyncedText = text) }
            }
        }
        viewModelScope.launch {
            syncRepository.lastSyncError.collect { error ->
                _uiState.update { it.copy(syncError = error) }
            }
        }
    }

    fun triggerSync() {
        viewModelScope.launch {
            syncRepository.sync()
        }
    }

    private fun observeAuthState() {
        viewModelScope.launch {
            authRepository.observeAuthState().collect { authState ->
                when (authState) {
                    is AuthState.Authenticated -> {
                        val authEmail = authState.user.email
                        if (!authEmail.isNullOrBlank()) {
                            authenticatedUserEmail = authEmail
                            val currentEmail = _uiState.value.senderEmail
                            if (currentEmail.isBlank() || currentEmail == "john@abcstudio.com") {
                                originalSenderEmail = authEmail
                                _uiState.update { current ->
                                    val updated = current.copy(
                                        accountName = authState.user.displayName ?: "Google User",
                                        accountEmail = authEmail,
                                        accountAvatarUrl = authState.user.avatarUrl,
                                        senderEmail = authEmail
                                    )
                                    updated.copy(hasUnsavedChanges = checkHasUnsavedChanges(updated))
                                }
                                return@collect
                            }
                        }
                        _uiState.update {
                            it.copy(
                                accountName = authState.user.displayName ?: "Google User",
                                accountEmail = authState.user.email,
                                accountAvatarUrl = authState.user.avatarUrl
                            )
                        }
                    }
                    else -> {
                        _uiState.update {
                            it.copy(
                                accountName = null,
                                accountEmail = null,
                                accountAvatarUrl = null
                            )
                        }
                    }
                }
            }
        }
    }

    private fun loadSettingsAndProfile() {
        viewModelScope.launch {
            repository.observeSettings()
                .catch { error ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = error.message) }
                }
                .collect { settings ->
                    val effectiveEmail = if (settings.senderEmail.isBlank() || settings.senderEmail == "john@abcstudio.com") {
                        authenticatedUserEmail ?: ""
                    } else {
                        settings.senderEmail
                    }

                    originalBusinessName = if (originalBusinessName.isBlank()) settings.businessName else originalBusinessName
                    originalSenderName = if (originalSenderName.isBlank()) settings.senderName else originalSenderName
                    originalSenderEmail = effectiveEmail
                    originalCurrencySymbol = if (originalCurrencySymbol.isBlank()) settings.defaultCurrencySymbol else originalCurrencySymbol
                    originalReminderTone = settings.defaultReminderTone
                    originalAutoAttachSignature = settings.autoAttachSignature
                    originalOverdueNotificationEnabled = settings.overdueNotificationEnabled

                    _uiState.update { current ->
                        val updated = current.copy(
                            businessName = if (current.businessName.isBlank()) settings.businessName else current.businessName,
                            senderName = if (current.senderName.isBlank()) settings.senderName else current.senderName,
                            senderEmail = effectiveEmail,
                            defaultCurrencySymbol = if (current.defaultCurrencySymbol.isBlank()) settings.defaultCurrencySymbol else current.defaultCurrencySymbol,
                            defaultReminderTone = settings.defaultReminderTone,
                            autoAttachSignature = settings.autoAttachSignature,
                            overdueNotificationEnabled = settings.overdueNotificationEnabled,
                            isLoading = false
                        )
                        updated.copy(hasUnsavedChanges = checkHasUnsavedChanges(updated))
                    }
                }
        }

        viewModelScope.launch {
            userProfileRepository.observeProfile()
                .catch { /* ignore */ }
                .collect { profile ->
                    if (profile != null) {
                        if (profile.businessName.isNotBlank()) originalBusinessName = profile.businessName
                        if (profile.fullName.isNotBlank()) originalSenderName = profile.fullName
                        originalPaymentDetails = profile.paymentDetails
                        if (profile.defaultCurrency.isNotBlank()) originalCurrencySymbol = profile.defaultCurrency

                        _uiState.update { current ->
                            val updated = current.copy(
                                businessName = if (profile.businessName.isNotBlank()) profile.businessName else current.businessName,
                                senderName = if (profile.fullName.isNotBlank()) profile.fullName else current.senderName,
                                paymentDetails = profile.paymentDetails,
                                defaultCurrencySymbol = if (profile.defaultCurrency.isNotBlank()) profile.defaultCurrency else current.defaultCurrencySymbol
                            )
                            updated.copy(hasUnsavedChanges = checkHasUnsavedChanges(updated))
                        }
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

    fun onPaymentDetailsChanged(details: String) {
        _uiState.update {
            val updated = it.copy(paymentDetails = details)
            updated.copy(hasUnsavedChanges = checkHasUnsavedChanges(updated))
        }
    }

    fun onCurrencySelected(symbol: String) {
        // Currency is fixed during onboarding and cannot be changed later.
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
        originalOverdueNotificationEnabled = enabled
        _uiState.update { current ->
            val updated = current.copy(overdueNotificationEnabled = enabled)
            updated.copy(hasUnsavedChanges = checkHasUnsavedChanges(updated))
        }

        viewModelScope.launch {
            val currentSettings = UserSettings(
                businessName = _uiState.value.businessName,
                senderName = _uiState.value.senderName,
                senderEmail = _uiState.value.senderEmail,
                defaultCurrencySymbol = _uiState.value.defaultCurrencySymbol,
                defaultReminderTone = _uiState.value.defaultReminderTone,
                autoAttachSignature = _uiState.value.autoAttachSignature,
                overdueNotificationEnabled = enabled
            )
            repository.updateSettings(currentSettings)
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
            val currentProfile = userProfileRepository.observeProfile().firstOrNull()
            val userId = currentProfile?.id ?: ""
            val updatedProfile = UserProfile(
                id = userId,
                fullName = state.senderName,
                businessName = state.businessName,
                defaultCurrency = state.defaultCurrencySymbol,
                paymentDetails = state.paymentDetails,
                onboardingCompleted = currentProfile?.onboardingCompleted ?: true
            )

            val profileResult = userProfileRepository.saveProfile(updatedProfile)
            val settingsResult = repository.updateSettings(newSettings)

            if (settingsResult.isSuccess && profileResult.isSuccess) {
                originalBusinessName = state.businessName
                originalSenderName = state.senderName
                originalSenderEmail = state.senderEmail
                originalPaymentDetails = state.paymentDetails
                originalReminderTone = state.defaultReminderTone
                originalAutoAttachSignature = state.autoAttachSignature
                originalOverdueNotificationEnabled = state.overdueNotificationEnabled

                _uiState.update {
                    it.copy(
                        isSaving = false,
                        hasUnsavedChanges = false,
                        userMessage = "Settings saved"
                    )
                }
            } else {
                val err = settingsResult.exceptionOrNull()?.message ?: profileResult.exceptionOrNull()?.message ?: "Failed to save settings."
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = err
                    )
                }
            }
        }
    }

    fun clearUserMessage() {
        _uiState.update { it.copy(userMessage = null) }
    }

    private fun checkHasUnsavedChanges(currentState: SettingsUiState): Boolean {
        return currentState.businessName != originalBusinessName ||
                currentState.senderName != originalSenderName ||
                currentState.senderEmail != originalSenderEmail ||
                currentState.paymentDetails != originalPaymentDetails ||
                currentState.defaultReminderTone != originalReminderTone ||
                currentState.autoAttachSignature != originalAutoAttachSignature
    }

    class Factory(
        private val repository: SettingsRepository = FakeSettingsRepository(),
        private val userProfileRepository: UserProfileRepository = FakeUserProfileRepository(),
        private val authRepository: AuthRepository = FakeAuthRepository(),
        private val syncRepository: SyncRepository = FakeSyncRepository()
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(repository, userProfileRepository, authRepository, syncRepository) as T
        }
    }
}
