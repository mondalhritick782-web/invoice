package com.businesspilot.domain.model

data class UserSettings(
    val businessName: String,
    val senderName: String,
    val senderEmail: String,
    val defaultCurrencySymbol: String,
    val defaultReminderTone: ReminderTone,
    val autoAttachSignature: Boolean,
    val overdueNotificationEnabled: Boolean
)
