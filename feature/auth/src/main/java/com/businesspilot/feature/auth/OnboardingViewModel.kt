package com.businesspilot.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.businesspilot.domain.model.AuthState
import com.businesspilot.domain.model.UserProfile
import com.businesspilot.domain.repository.AuthRepository
import com.businesspilot.domain.repository.FakeAuthRepository
import com.businesspilot.domain.repository.FakeUserProfileRepository
import com.businesspilot.domain.repository.UserProfileRepository
import com.businesspilot.domain.model.ReminderTone
import com.businesspilot.domain.model.UserSettings
import com.businesspilot.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class OnboardingViewModel(
    private val userProfileRepository: UserProfileRepository = FakeUserProfileRepository(),
    private val authRepository: AuthRepository = FakeAuthRepository(),
    private val settingsRepository: SettingsRepository? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    init {
        loadInitialData()
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            authRepository.observeAuthState().collect { authState ->
                if (authState is AuthState.Authenticated) {
                    val googleName = authState.user.displayName ?: ""
                    _uiState.update { currentState ->
                        if (currentState.fullName.isBlank() && googleName.isNotBlank()) {
                            currentState.copy(fullName = googleName)
                        } else currentState
                    }
                }
            }
        }

        viewModelScope.launch {
            userProfileRepository.observeProfile().collect { profile ->
                if (profile != null) {
                    _uiState.update { currentState ->
                        currentState.copy(
                            fullName = if (currentState.fullName.isBlank()) profile.fullName else currentState.fullName,
                            businessName = if (currentState.businessName.isBlank()) profile.businessName else currentState.businessName,
                            defaultCurrency = if (profile.defaultCurrency.isNotBlank()) profile.defaultCurrency else currentState.defaultCurrency,
                            paymentDetails = if (currentState.paymentDetails.isBlank()) profile.paymentDetails else currentState.paymentDetails,
                            isCompleted = profile.onboardingCompleted
                        )
                    }
                }
            }
        }
    }

    fun onFullNameChanged(name: String) {
        _uiState.update { it.copy(fullName = name) }
    }

    fun onBusinessNameChanged(name: String) {
        _uiState.update {
            it.copy(
                businessName = name,
                businessNameError = if (name.isBlank()) "Business / Freelance name is required" else null
            )
        }
    }

    fun onCurrencySelected(currency: String) {
        _uiState.update { it.copy(defaultCurrency = currency) }
    }

    fun onPaymentDetailsChanged(details: String) {
        _uiState.update { it.copy(paymentDetails = details) }
    }

    fun submitOnboarding(onSuccess: () -> Unit) {
        val state = _uiState.value
        if (state.businessName.isBlank()) {
            _uiState.update { it.copy(businessNameError = "Business / Freelance name is required") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            val currentUserId = (authRepository.observeAuthState().firstOrNull() as? AuthState.Authenticated)?.user?.id ?: ""
            val profile = UserProfile(
                id = currentUserId,
                fullName = state.fullName,
                businessName = state.businessName,
                defaultCurrency = state.defaultCurrency,
                paymentDetails = state.paymentDetails,
                onboardingCompleted = true
            )

            if (settingsRepository != null) {
                val currentSettings = settingsRepository.observeSettings().firstOrNull()
                val updatedSettings = (currentSettings ?: UserSettings(
                    businessName = state.businessName,
                    senderName = state.fullName,
                    senderEmail = "",
                    defaultCurrencySymbol = state.defaultCurrency,
                    defaultReminderTone = ReminderTone.PROFESSIONAL,
                    autoAttachSignature = true,
                    overdueNotificationEnabled = true
                )).copy(
                    businessName = state.businessName,
                    senderName = if (state.fullName.isNotBlank()) state.fullName else (currentSettings?.senderName ?: ""),
                    defaultCurrencySymbol = state.defaultCurrency
                )
                settingsRepository.updateSettings(updatedSettings)
            }

            val result = userProfileRepository.saveProfile(profile)
            result.fold(
                onSuccess = {
                    _uiState.update { it.copy(isSaving = false, isCompleted = true) }
                    onSuccess()
                },
                onFailure = { error ->
                    _uiState.update { it.copy(isSaving = false) }
                }
            )
        }
    }

    class Factory(
        private val userProfileRepository: UserProfileRepository,
        private val authRepository: AuthRepository,
        private val settingsRepository: SettingsRepository? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return OnboardingViewModel(userProfileRepository, authRepository, settingsRepository) as T
        }
    }
}
