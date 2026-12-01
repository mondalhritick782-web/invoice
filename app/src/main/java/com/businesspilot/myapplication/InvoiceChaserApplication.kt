package com.businesspilot.myapplication

import android.app.Application
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Room
import com.businesspilot.data.db.AppDatabase
import com.businesspilot.data.repository.DataStoreSettingsRepository
import com.businesspilot.data.repository.RoomClientRepository
import com.businesspilot.data.repository.RoomDashboardRepository
import com.businesspilot.data.repository.RoomInvoiceRepository
import com.businesspilot.data.repository.RoomReminderRepository
import com.businesspilot.data.repository.RoomUserProfileRepository
import com.businesspilot.data.repository.SupabaseAuthRepository
import com.businesspilot.data.sync.SupabaseSyncManager
import com.businesspilot.domain.repository.AuthRepository
import com.businesspilot.domain.repository.ClientRepository
import com.businesspilot.domain.repository.DashboardRepository
import com.businesspilot.domain.repository.InvoiceRepository
import com.businesspilot.domain.repository.ReminderRepository
import com.businesspilot.domain.repository.SettingsRepository
import com.businesspilot.domain.repository.UserProfileRepository

private val Application.dataStore by preferencesDataStore(name = "user_settings")

class AppContainer(private val application: Application) {

    val database: AppDatabase by lazy {
        Room.databaseBuilder(
            application,
            AppDatabase::class.java,
            "invoice_chaser.db"
        )
        .addMigrations(AppDatabase.MIGRATION_2_3, AppDatabase.MIGRATION_3_4, AppDatabase.MIGRATION_4_5)
        .fallbackToDestructiveMigration(dropAllTables = true)
        .build()
    }

    val syncManager: SupabaseSyncManager by lazy {
        SupabaseSyncManager(database = database)
    }

    val settingsRepository: SettingsRepository by lazy {
        DataStoreSettingsRepository(application.dataStore)
    }

    val userProfileRepository: UserProfileRepository by lazy {
        RoomUserProfileRepository(
            userProfileDao = database.userProfileDao(),
            settingsRepository = settingsRepository,
            syncManager = syncManager
        )
    }

    val dashboardRepository: DashboardRepository by lazy {
        RoomDashboardRepository(
            invoiceDao = database.invoiceDao(),
            settingsRepository = settingsRepository
        )
    }

    val invoiceRepository: InvoiceRepository by lazy {
        RoomInvoiceRepository(
            invoiceDao = database.invoiceDao(),
            clientDao = database.clientDao(),
            settingsRepository = settingsRepository,
            syncManager = syncManager
        )
    }

    val clientRepository: ClientRepository by lazy {
        RoomClientRepository(
            clientDao = database.clientDao(),
            invoiceDao = database.invoiceDao(),
            communicationEventDao = database.communicationEventDao(),
            settingsRepository = settingsRepository,
            syncManager = syncManager
        )
    }

    val reminderRepository: ReminderRepository by lazy {
        RoomReminderRepository(
            invoiceDao = database.invoiceDao(),
            communicationEventDao = database.communicationEventDao(),
            settingsRepository = settingsRepository,
            userProfileRepository = userProfileRepository,
            syncManager = syncManager
        )
    }

    val authRepository: AuthRepository by lazy {
        SupabaseAuthRepository(syncManager = syncManager)
    }
}

class InvoiceChaserApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)

        com.businesspilot.data.worker.OverdueNotificationScheduler.scheduleDailyCheck(this)
    }
}
