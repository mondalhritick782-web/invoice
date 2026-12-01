package com.businesspilot.feature.auth

data class OnboardingUiState(
    val fullName: String = "",
    val businessName: String = "",
    val defaultCurrency: String = "USD $",
    val paymentDetails: String = "",
    val businessNameError: String? = null,
    val isSaving: Boolean = false,
    val isCompleted: Boolean = false
)
