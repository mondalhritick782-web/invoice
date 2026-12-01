package com.businesspilot.feature.clients

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.businesspilot.domain.repository.ClientRepository
import com.businesspilot.domain.repository.FakeClientRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ClientsListViewModel(
    private val repository: ClientRepository = FakeClientRepository()
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")

    val uiState: StateFlow<ClientsListUiState> = combine(
        repository.observeClients(),
        searchQuery
    ) { allClients, query ->
        val trimmedQuery = query.trim()

        val filtered = allClients.filter { client ->
            trimmedQuery.isBlank() ||
                    client.companyName.contains(trimmedQuery, ignoreCase = true) ||
                    client.phone.contains(trimmedQuery, ignoreCase = true) ||
                    client.email.contains(trimmedQuery, ignoreCase = true)
        }

        if (allClients.isEmpty()) {
            ClientsListUiState.Empty
        } else if (filtered.isEmpty()) {
            ClientsListUiState.EmptyFilterResult(searchQuery = query)
        } else {
            ClientsListUiState.Success(
                clients = filtered,
                searchQuery = query
            )
        }
    }.catch { throwable ->
        emit(ClientsListUiState.Error(throwable.message ?: "Failed to load clients."))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ClientsListUiState.Loading
    )

    fun onSearchQueryChanged(query: String) {
        searchQuery.value = query
    }

    fun clearFilters() {
        searchQuery.value = ""
    }

    fun addClient(
        name: String,
        phone: String,
        email: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            if (name.isBlank()) {
                onError("Client name is required")
                return@launch
            }
            val result = repository.addClient(name = name, phone = phone, email = email)
            result.fold(
                onSuccess = { onSuccess() },
                onFailure = { error -> onError(error.message ?: "Failed to add client") }
            )
        }
    }

    class Factory(
        private val repository: ClientRepository = FakeClientRepository()
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ClientsListViewModel(repository) as T
        }
    }
}
