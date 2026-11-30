package com.businesspilot.domain.repository

import com.businesspilot.domain.model.ReminderTone
import com.businesspilot.domain.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class FakeSettingsRepository : SettingsRepository {

    private val settingsState = MutableStateFlow(
        UserSettings(
            businessName = "ABC Studio",
            senderName = "John Smith",
            senderEmail = "john@abcstudio.com",
            defaultCurrencySymbol = "$ USD",
            defaultReminderTone = ReminderTone.PROFESSIONAL,
            autoAttachSignature = true,
            overdueNotificationEnabled = true
        )
    )

    override fun observeSettings(): Flow<UserSettings> {
        return settingsState.asStateFlow()
    }

    override suspend fun updateSettings(settings: UserSettings): Result<Unit> {
        settingsState.value = settings
        return Result.success(Unit)
    }
}
