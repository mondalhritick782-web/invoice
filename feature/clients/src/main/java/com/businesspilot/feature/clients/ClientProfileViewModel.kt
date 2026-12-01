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
import kotlinx.coroutines.launch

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

    fun updateClient(
        companyName: String,
        phone: String,
        email: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            if (companyName.isBlank()) {
                onError("Client name is required")
                return@launch
            }
            val result = repository.updateClient(
                clientId = clientId,
                companyName = companyName,
                phone = phone,
                email = email
            )
            result.fold(
                onSuccess = { onSuccess() },
                onFailure = { error -> onError(error.message ?: "Failed to update client") }
            )
        }
    }

    fun deleteClient(
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.deleteClient(clientId)
            result.fold(
                onSuccess = { onSuccess() },
                onFailure = { error -> onError(error.message ?: "Failed to delete client") }
            )
        }
    }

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
