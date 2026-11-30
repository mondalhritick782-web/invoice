package com.businesspilot.domain.model

data class GeneratedReminder(
    val tone: ReminderTone,
    val subject: String,
    val body: String,
    val isEdited: Boolean = false
)
