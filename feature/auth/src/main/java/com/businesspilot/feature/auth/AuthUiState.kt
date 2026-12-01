package com.businesspilot.feature.auth

import com.businesspilot.domain.model.AuthState

data class AuthUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val authState: AuthState = AuthState.Loading
)
