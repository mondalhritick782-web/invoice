package com.businesspilot.feature.settings

import com.businesspilot.domain.model.ReminderTone

data class SettingsUiState(
    val businessName: String = "",
    val senderName: String = "",
    val senderEmail: String = "",
    val defaultCurrencySymbol: String = "$ USD",
    val defaultReminderTone: ReminderTone = ReminderTone.PROFESSIONAL,
    val autoAttachSignature: Boolean = true,
    val overdueNotificationEnabled: Boolean = true,
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val hasUnsavedChanges: Boolean = false,
    val userMessage: String? = null,
    val errorMessage: String? = null
)
