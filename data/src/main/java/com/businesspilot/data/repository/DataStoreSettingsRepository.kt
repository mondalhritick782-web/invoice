package com.businesspilot.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.businesspilot.domain.model.ReminderTone
import com.businesspilot.domain.model.UserSettings
import com.businesspilot.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class DataStoreSettingsRepository(
    private val dataStore: DataStore<Preferences>
) : SettingsRepository {

    private object Keys {
        val BUSINESS_NAME = stringPreferencesKey("business_name")
        val SENDER_NAME = stringPreferencesKey("sender_name")
        val SENDER_EMAIL = stringPreferencesKey("sender_email")
        val DEFAULT_CURRENCY = stringPreferencesKey("default_currency")
        val DEFAULT_REMINDER_TONE = stringPreferencesKey("default_reminder_tone")
        val AUTO_ATTACH_SIGNATURE = booleanPreferencesKey("auto_attach_signature")
        val OVERDUE_NOTIFICATION_ENABLED = booleanPreferencesKey("overdue_notification_enabled")
    }

    override fun observeSettings(): Flow<UserSettings> {
        return dataStore.data.map { prefs ->
            val toneName = prefs[Keys.DEFAULT_REMINDER_TONE] ?: ReminderTone.PROFESSIONAL.name
            val tone = try {
                ReminderTone.valueOf(toneName)
            } catch (e: Exception) {
                ReminderTone.PROFESSIONAL
            }

            UserSettings(
                businessName = prefs[Keys.BUSINESS_NAME] ?: "ABC Studio",
                senderName = prefs[Keys.SENDER_NAME] ?: "John Smith",
                senderEmail = prefs[Keys.SENDER_EMAIL] ?: "john@abcstudio.com",
                defaultCurrencySymbol = prefs[Keys.DEFAULT_CURRENCY] ?: "$ USD",
                defaultReminderTone = tone,
                autoAttachSignature = prefs[Keys.AUTO_ATTACH_SIGNATURE] ?: true,
                overdueNotificationEnabled = prefs[Keys.OVERDUE_NOTIFICATION_ENABLED] ?: true
            )
        }
    }

    override suspend fun updateSettings(settings: UserSettings): Result<Unit> {
        return try {
            dataStore.edit { prefs ->
                prefs[Keys.BUSINESS_NAME] = settings.businessName
                prefs[Keys.SENDER_NAME] = settings.senderName
                prefs[Keys.SENDER_EMAIL] = settings.senderEmail
                prefs[Keys.DEFAULT_CURRENCY] = settings.defaultCurrencySymbol
                prefs[Keys.DEFAULT_REMINDER_TONE] = settings.defaultReminderTone.name
                prefs[Keys.AUTO_ATTACH_SIGNATURE] = settings.autoAttachSignature
                prefs[Keys.OVERDUE_NOTIFICATION_ENABLED] = settings.overdueNotificationEnabled
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
