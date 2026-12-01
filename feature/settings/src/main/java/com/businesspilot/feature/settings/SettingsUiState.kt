package com.businesspilot.feature.settings

import com.businesspilot.domain.model.ReminderTone

data class SettingsUiState(
    val businessName: String = "",
    val senderName: String = "",
    val senderEmail: String = "",
    val paymentDetails: String = "",
    val defaultCurrencySymbol: String = "INR ₹",
    val defaultReminderTone: ReminderTone = ReminderTone.PROFESSIONAL,
    val autoAttachSignature: Boolean = true,
    val overdueNotificationEnabled: Boolean = true,
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val isSyncing: Boolean = false,
    val lastSyncedText: String? = null,
    val syncError: String? = null,
    val hasUnsavedChanges: Boolean = false,
    val userMessage: String? = null,
    val errorMessage: String? = null,
    val accountName: String? = null,
    val accountEmail: String? = null,
    val accountAvatarUrl: String? = null
)
