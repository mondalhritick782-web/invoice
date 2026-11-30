package com.businesspilot.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.businesspilot.domain.repository.DashboardRepository
import com.businesspilot.domain.repository.FakeDashboardRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class DashboardViewModel(
    private val repository: DashboardRepository = FakeDashboardRepository()
) : ViewModel() {

    val uiState: StateFlow<DashboardUiState> = repository.getDashboardSummary()
        .map { summary ->
            if (summary.activities.isEmpty() && (summary.outstandingAmount == "$0" || summary.outstandingAmount == "$0.00" || summary.outstandingAmount == "0")) {
                DashboardUiState.Empty
            } else {
                DashboardUiState.Success(summary)
            }
        }
        .catch { throwable ->
            emit(DashboardUiState.Error(throwable.message ?: "An unexpected error occurred."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DashboardUiState.Loading
        )

    class Factory(private val repository: DashboardRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DashboardViewModel(repository) as T
        }
    }
}
