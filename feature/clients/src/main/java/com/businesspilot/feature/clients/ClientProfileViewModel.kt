package com.businesspilot.feature.clients

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.businesspilot.domain.repository.ClientRepository
import com.businesspilot.domain.repository.FakeClientRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class ClientProfileViewModel(
    private val clientId: String = "client_abc",
    private val repository: ClientRepository = FakeClientRepository()
) : ViewModel() {

    val uiState: StateFlow<ClientProfileUiState> = repository.observeClientProfile(clientId)
        .map { profile ->
            ClientProfileUiState.Success(profile) as ClientProfileUiState
        }
        .catch { throwable ->
            emit(ClientProfileUiState.Error(throwable.message ?: "Failed to load client profile."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ClientProfileUiState.Loading
        )

    val clientsListUiState: StateFlow<ClientsListUiState> = repository.observeClients()
        .map { clients ->
            ClientsListUiState.Success(clients) as ClientsListUiState
        }
        .catch { throwable ->
            emit(ClientsListUiState.Error(throwable.message ?: "Failed to load clients."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ClientsListUiState.Loading
        )

    class Factory(
        private val clientId: String = "client_abc",
        private val repository: ClientRepository = FakeClientRepository()
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ClientProfileViewModel(clientId, repository) as T
        }
    }
}
