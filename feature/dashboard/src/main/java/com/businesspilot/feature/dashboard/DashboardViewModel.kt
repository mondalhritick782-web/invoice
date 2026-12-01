package com.businesspilot.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.businesspilot.domain.model.InvoiceStatus
import com.businesspilot.domain.model.PaymentActivity
import com.businesspilot.domain.repository.DashboardRepository
import com.businesspilot.domain.repository.FakeDashboardRepository
import com.businesspilot.domain.repository.FakeInvoiceRepository
import com.businesspilot.domain.repository.FakeUserProfileRepository
import com.businesspilot.domain.repository.InvoiceRepository
import com.businesspilot.domain.repository.UserProfileRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

import com.businesspilot.domain.util.CurrencyFormatter

class DashboardViewModel(
    private val repository: DashboardRepository = FakeDashboardRepository(),
    private val invoiceRepository: InvoiceRepository = FakeInvoiceRepository(),
    private val userProfileRepository: UserProfileRepository = FakeUserProfileRepository()
) : ViewModel() {

    val uiState: StateFlow<DashboardUiState> = combine(
        repository.getDashboardSummary(),
        userProfileRepository.observeProfile()
    ) { summary, profile ->
        val businessName = profile?.businessName?.trim()?.ifEmpty { null } ?: "Your Payment Overview"

        val isZeroAmount = summary.outstandingAmount == "$0" || summary.outstandingAmount == "₹0" || summary.outstandingAmount == "0" || summary.outstandingAmount == "$0.00" || summary.outstandingAmount == "₹0.00"
        if (summary.activities.isEmpty() && isZeroAmount) {
            DashboardUiState.Empty
        } else {
            val formattedOutstanding = formatCurrencyString(summary.outstandingAmount)
            val formattedOverdue = formatCurrencyString(summary.overdueAmount)
            val formattedDueSoon = formatCurrencyString(summary.dueSoonAmount)
            val formattedPaid = formatCurrencyString(summary.paidAmount)

            val overdueCount = if (summary.overdueCount > 0) summary.overdueCount else summary.activities.count { it.status == InvoiceStatus.OVERDUE }
            val dueSoonCount = if (summary.dueSoonCount > 0) summary.dueSoonCount else summary.activities.count { it.status == InvoiceStatus.DUE_SOON }
            val paidCount = if (summary.paidCount > 0) summary.paidCount else summary.activities.count { it.status == InvoiceStatus.PAID }
            val unpaidCount = if (summary.unpaidCount > 0) summary.unpaidCount else summary.activities.count { it.status != InvoiceStatus.PAID }

            val oldestOverdueId = summary.oldestOverdueInvoiceId
                ?: summary.activities.filter { it.status == InvoiceStatus.OVERDUE }
                    .minByOrNull { it.dueDateEpochMillis }?.id

            val formattedActivities = summary.activities.map { activity ->
                val clientName = activity.clientName.trim().ifEmpty { activity.invoiceNumber }
                activity.copy(
                    clientName = clientName,
                    amountFormatted = formatCurrencyString(activity.amountFormatted)
                )
            }

            val sortedActivities = sortActivities(formattedActivities).take(8)

            val updatedSummary = summary.copy(
                outstandingAmount = formattedOutstanding,
                overdueAmount = formattedOverdue,
                dueSoonAmount = formattedDueSoon,
                paidAmount = formattedPaid,
                overdueCount = overdueCount,
                dueSoonCount = dueSoonCount,
                paidCount = paidCount,
                unpaidCount = unpaidCount,
                activities = sortedActivities,
                oldestOverdueInvoiceId = oldestOverdueId,
                businessName = businessName
            )

            DashboardUiState.Success(updatedSummary)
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

    fun markAsPaid(invoiceId: String, isPaid: Boolean = true) {
        viewModelScope.launch {
            val status = if (isPaid) InvoiceStatus.PAID else InvoiceStatus.UNPAID
            invoiceRepository.updateInvoiceStatus(invoiceId, status)
        }
    }

    class Factory(
        private val repository: DashboardRepository,
        private val invoiceRepository: InvoiceRepository = FakeInvoiceRepository(),
        private val userProfileRepository: UserProfileRepository = FakeUserProfileRepository()
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DashboardViewModel(repository, invoiceRepository, userProfileRepository) as T
        }
    }

    companion object {
        fun formatCurrencyString(raw: String): String = CurrencyFormatter.formatCurrencyString(raw)

        fun sortActivities(activities: List<PaymentActivity>): List<PaymentActivity> {
            val overdue = activities.filter { it.status == InvoiceStatus.OVERDUE }
                .sortedWith(compareBy<PaymentActivity> { it.dueDateEpochMillis }.thenBy { it.invoiceNumber })
            val unpaidOrDueSoon = activities.filter { it.status == InvoiceStatus.DUE_SOON || it.status == InvoiceStatus.UNPAID }
                .sortedWith(compareBy<PaymentActivity> { it.dueDateEpochMillis }.thenBy { it.invoiceNumber })

            return overdue + unpaidOrDueSoon
        }
    }
}
