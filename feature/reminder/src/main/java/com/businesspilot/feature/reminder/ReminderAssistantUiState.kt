package com.businesspilot.feature.reminder

import com.businesspilot.domain.model.CommunicationEvent
import com.businesspilot.domain.model.GeneratedReminder
import com.businesspilot.domain.model.InvoiceDetail
import com.businesspilot.domain.model.ReminderTone

sealed interface ReminderAssistantUiState {
    data object Loading : ReminderAssistantUiState
    data class Success(
        val invoiceDetail: InvoiceDetail,
        val selectedTone: ReminderTone = ReminderTone.PROFESSIONAL,
        val generatedReminder: GeneratedReminder,
        val isRegenerating: Boolean = false,
        val isEditing: Boolean = false,
        val editedBody: String = "",
        val history: List<CommunicationEvent> = emptyList(),
        val userMessage: String? = null
    ) : ReminderAssistantUiState
    data class Error(val message: String) : ReminderAssistantUiState
}
