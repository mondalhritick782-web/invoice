package com.businesspilot.domain.model

data class GeneratedReminder(
    val tone: ReminderTone,
    val message: String,
    val isEdited: Boolean = false
)
