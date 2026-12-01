package com.businesspilot.feature.clients

import com.businesspilot.domain.model.ClientProfile
import com.businesspilot.domain.model.ClientSummary

sealed interface ClientProfileUiState {
    data object Loading : ClientProfileUiState
    data class Success(val profile: ClientProfile) : ClientProfileUiState
    data class Error(val message: String) : ClientProfileUiState
}

sealed interface ClientsListUiState {
    data object Loading : ClientsListUiState
    data class Success(
        val clients: List<ClientSummary>,
        val searchQuery: String = ""
    ) : ClientsListUiState
    data class EmptyFilterResult(
        val searchQuery: String
    ) : ClientsListUiState
    data object Empty : ClientsListUiState
    data class Error(val message: String) : ClientsListUiState
}
