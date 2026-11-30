package com.businesspilot.data.generator

import com.businesspilot.domain.model.GeneratedReminder
import com.businesspilot.domain.model.InvoiceDetail
import com.businesspilot.domain.model.ReminderTone
import com.businesspilot.domain.model.UserSettings

interface AiReminderGenerator {
    suspend fun generate(
        detail: InvoiceDetail,
        tone: ReminderTone,
        settings: UserSettings
    ): Result<GeneratedReminder>
}
