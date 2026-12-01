package com.businesspilot.data.sync

import android.util.Log
import com.businesspilot.data.db.AppDatabase
import com.businesspilot.data.db.entity.ClientEntity
import com.businesspilot.data.db.entity.CommunicationEventEntity
import com.businesspilot.data.db.entity.InvoiceEntity
import com.businesspilot.data.db.entity.UserProfileEntity
import com.businesspilot.data.dto.ClientDto
import com.businesspilot.data.dto.CommunicationEventDto
import com.businesspilot.data.dto.InvoiceDto
import com.businesspilot.data.dto.UserProfileDto
import com.businesspilot.data.dto.toDto
import com.businesspilot.data.dto.toEntity
import com.businesspilot.domain.repository.SyncRepository
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

fun sanitizeSyncErrorMessage(throwable: Throwable?): String {
    if (throwable == null) return "Sync failed. Please try again."
    val msg = throwable.message ?: return "Sync failed. Please try again."

    if (throwable is java.net.UnknownHostException ||
        throwable is java.net.ConnectException ||
        msg.contains("Unable to resolve host", ignoreCase = true) ||
        msg.contains("Failed to connect", ignoreCase = true)
    ) {
        return "No internet connection"
    }

    if (msg.contains("401") ||
        msg.contains("403") ||
        msg.contains("permission", ignoreCase = true) ||
        msg.contains("JWT", ignoreCase = true) ||
        msg.contains("unauthorized", ignoreCase = true)
    ) {
        return "Sync failed: permission denied"
    }

    var cleaned = msg
    if (cleaned.contains("URL:")) cleaned = cleaned.split("URL:")[0]
    if (cleaned.contains("Headers:")) cleaned = cleaned.split("Headers:")[0]
    if (cleaned.contains("Bearer")) cleaned = cleaned.split("Bearer")[0]
    if (cleaned.contains("\n\tat ")) cleaned = cleaned.split("\n\tat ")[0]
    if (cleaned.contains("\tat ")) cleaned = cleaned.split("\tat ")[0]
    cleaned = cleaned.trim()

    return if (cleaned.isNotBlank() && cleaned.length < 100 && !cleaned.contains("\n") && !cleaned.contains("at ")) {
        cleaned
    } else {
        "Sync failed. Please try again."
    }
}

class SupabaseSyncManager(
    private val database: AppDatabase,
    private val supabaseClient: SupabaseClient = com.businesspilot.data.supabase.supabaseClient,
    private val externalScope: CoroutineScope = CoroutineScope(Dispatchers.IO)
) : SyncRepository {

    private val _isSyncing = MutableStateFlow(false)
    override val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _lastSyncedEpochMillis = MutableStateFlow<Long?>(null)
    override val lastSyncedEpochMillis: StateFlow<Long?> = _lastSyncedEpochMillis.asStateFlow()

    private val _lastSyncError = MutableStateFlow<String?>(null)
    override val lastSyncError: StateFlow<String?> = _lastSyncError.asStateFlow()

    private val _hasCompletedInitialProfileSync = MutableStateFlow(false)
    override val hasCompletedInitialProfileSync: StateFlow<Boolean> = _hasCompletedInitialProfileSync.asStateFlow()

    override suspend fun sync(): Result<Unit> = pullAllFromRemote()

    suspend fun pullAllFromRemote(): Result<Unit> = withContext(Dispatchers.IO) {
        val currentUserId = supabaseClient.auth.currentUserOrNull()?.id
        if (currentUserId == null) {
            val errorMsg = "User not authenticated with Supabase"
            Log.e("SupabaseSync", errorMsg)
            _lastSyncError.value = errorMsg
            _isSyncing.value = false
            _hasCompletedInitialProfileSync.value = true
            return@withContext Result.failure(IllegalStateException(errorMsg))
        }

        _isSyncing.value = true
        _lastSyncError.value = null

        runCatching {
            // 1. Fetch remote DTOs (RLS filters automatically to current user)
            val remoteProfiles = runCatching { supabaseClient.from("user_profiles").select().decodeList<UserProfileDto>() }.getOrDefault(emptyList())
            val remoteClients = supabaseClient.from("clients").select().decodeList<ClientDto>()
            val remoteInvoices = supabaseClient.from("invoices").select().decodeList<InvoiceDto>()
            val remoteEvents = supabaseClient.from("communication_events").select().decodeList<CommunicationEventDto>()

            // 2. Upsert into Room in dependency order: user_profiles -> clients -> invoices -> communication_events
            if (remoteProfiles.isNotEmpty()) {
                database.userProfileDao().upsertProfile(remoteProfiles.first().toEntity())
            }
            if (remoteClients.isNotEmpty()) {
                database.clientDao().insertClients(remoteClients.map { it.toEntity() })
            }
            if (remoteInvoices.isNotEmpty()) {
                database.invoiceDao().insertInvoices(remoteInvoices.map { it.toEntity() })
            }
            if (remoteEvents.isNotEmpty()) {
                val eventsToInsert = remoteEvents.map { dto ->
                    val clientId = database.invoiceDao().getInvoiceById(dto.invoiceId)?.clientId ?: "client_unknown"
                    dto.toEntity(clientId)
                }
                database.communicationEventDao().insertEvents(eventsToInsert)
            }

            // 3. Pending push on sync: upsert any local records to Supabase
            val localProfile = database.userProfileDao().getProfile()
            val localClients = database.clientDao().getAllClients()
            val localInvoices = database.invoiceDao().getAllInvoices()
            val localEvents = database.communicationEventDao().getAllEvents()

            if (localProfile != null) {
                supabaseClient.from("user_profiles").upsert(localProfile.toDto())
            }
            if (localClients.isNotEmpty()) {
                val clientDtos = localClients.map { it.toDto(currentUserId) }
                supabaseClient.from("clients").upsert(clientDtos)
            }
            if (localInvoices.isNotEmpty()) {
                val invoiceDtos = localInvoices.map { it.toDto(currentUserId) }
                supabaseClient.from("invoices").upsert(invoiceDtos)
            }
            if (localEvents.isNotEmpty()) {
                val eventDtos = localEvents.map { it.toDto(currentUserId) }
                supabaseClient.from("communication_events").upsert(eventDtos)
            }

            _lastSyncedEpochMillis.value = System.currentTimeMillis()
            _lastSyncError.value = null
            Unit
        }.onFailure { e ->
            Log.e("SupabaseSync", "Error during pullAllFromRemote: ${e.message}", e)
            _lastSyncError.value = sanitizeSyncErrorMessage(e)
        }.also {
            _isSyncing.value = false
            _hasCompletedInitialProfileSync.value = true
        }
    }

    fun pushClientUpsert(clientEntity: ClientEntity) {
        externalScope.launch {
            val currentUserId = supabaseClient.auth.currentUserOrNull()?.id
            if (currentUserId == null) {
                val errorMsg = "User not authenticated with Supabase"
                Log.e("SupabaseSync", errorMsg)
                _lastSyncError.value = errorMsg
                return@launch
            }
            runCatching {
                supabaseClient.from("clients").upsert(clientEntity.toDto(currentUserId))
            }.onSuccess {
                _lastSyncError.value = null
            }.onFailure { e ->
                Log.e("SupabaseSync", "Failed to push client upsert", e)
                _lastSyncError.value = sanitizeSyncErrorMessage(e)
            }
        }
    }

    fun pushInvoiceUpsert(invoiceEntity: InvoiceEntity) {
        externalScope.launch {
            val currentUserId = supabaseClient.auth.currentUserOrNull()?.id
            if (currentUserId == null) {
                val errorMsg = "User not authenticated with Supabase"
                Log.e("SupabaseSync", errorMsg)
                _lastSyncError.value = errorMsg
                return@launch
            }
            runCatching {
                val parentClient = database.clientDao().getClientById(invoiceEntity.clientId)
                if (parentClient != null) {
                    supabaseClient.from("clients").upsert(parentClient.toDto(currentUserId))
                }
                supabaseClient.from("invoices").upsert(invoiceEntity.toDto(currentUserId))
            }.onSuccess {
                _lastSyncError.value = null
            }.onFailure { e ->
                Log.e("SupabaseSync", "Failed to push invoice upsert", e)
                _lastSyncError.value = sanitizeSyncErrorMessage(e)
            }
        }
    }

    fun pushCommunicationEventUpsert(eventEntity: CommunicationEventEntity) {
        externalScope.launch {
            val currentUserId = supabaseClient.auth.currentUserOrNull()?.id
            if (currentUserId == null) {
                val errorMsg = "User not authenticated with Supabase"
                Log.e("SupabaseSync", errorMsg)
                _lastSyncError.value = errorMsg
                return@launch
            }
            runCatching {
                val parentInvoice = database.invoiceDao().getInvoiceById(eventEntity.invoiceId)
                if (parentInvoice != null) {
                    val parentClient = database.clientDao().getClientById(parentInvoice.clientId)
                    if (parentClient != null) {
                        supabaseClient.from("clients").upsert(parentClient.toDto(currentUserId))
                    }
                    supabaseClient.from("invoices").upsert(parentInvoice.toDto(currentUserId))
                }
                supabaseClient.from("communication_events").upsert(eventEntity.toDto(currentUserId))
            }.onSuccess {
                _lastSyncError.value = null
            }.onFailure { e ->
                Log.e("SupabaseSync", "Failed to push communication event upsert", e)
                _lastSyncError.value = sanitizeSyncErrorMessage(e)
            }
        }
    }

    fun pushClientDelete(clientId: String) {
        externalScope.launch {
            val currentUserId = supabaseClient.auth.currentUserOrNull()?.id
            if (currentUserId == null) {
                val errorMsg = "User not authenticated with Supabase"
                Log.e("SupabaseSync", errorMsg)
                _lastSyncError.value = errorMsg
                return@launch
            }
            runCatching {
                // Delete child records in dependency order: communication_events -> invoices -> clients
                val clientInvoices = database.invoiceDao().getAllInvoices().filter { it.clientId == clientId }
                for (inv in clientInvoices) {
                    supabaseClient.from("communication_events").delete { filter { eq("invoice_id", inv.invoiceId) } }
                }
                supabaseClient.from("invoices").delete { filter { eq("client_id", clientId) } }
                supabaseClient.from("clients").delete { filter { eq("id", clientId) } }
            }.onSuccess {
                _lastSyncError.value = null
            }.onFailure { e ->
                Log.e("SupabaseSync", "Failed to push client delete", e)
                _lastSyncError.value = sanitizeSyncErrorMessage(e)
            }
        }
    }

    fun pushInvoiceDelete(invoiceId: String) {
        externalScope.launch {
            val currentUserId = supabaseClient.auth.currentUserOrNull()?.id
            if (currentUserId == null) {
                val errorMsg = "User not authenticated with Supabase"
                Log.e("SupabaseSync", errorMsg)
                _lastSyncError.value = errorMsg
                return@launch
            }
            runCatching {
                // Delete child communication_events first, then invoice
                supabaseClient.from("communication_events").delete { filter { eq("invoice_id", invoiceId) } }
                supabaseClient.from("invoices").delete { filter { eq("id", invoiceId) } }
            }.onSuccess {
                _lastSyncError.value = null
            }.onFailure { e ->
                Log.e("SupabaseSync", "Failed to push invoice delete", e)
                _lastSyncError.value = sanitizeSyncErrorMessage(e)
            }
        }
    }

    fun pushCommunicationEventDelete(eventId: String) {
        externalScope.launch {
            val currentUserId = supabaseClient.auth.currentUserOrNull()?.id
            if (currentUserId == null) {
                val errorMsg = "User not authenticated with Supabase"
                Log.e("SupabaseSync", errorMsg)
                _lastSyncError.value = errorMsg
                return@launch
            }
            runCatching {
                supabaseClient.from("communication_events").delete { filter { eq("id", eventId) } }
            }.onSuccess {
                _lastSyncError.value = null
            }.onFailure { e ->
                Log.e("SupabaseSync", "Failed to push event delete", e)
                _lastSyncError.value = sanitizeSyncErrorMessage(e)
            }
        }
    }

    fun pushUserProfileUpsert(profileEntity: UserProfileEntity) {
        externalScope.launch {
            val currentUserId = supabaseClient.auth.currentUserOrNull()?.id
            if (currentUserId == null) {
                val errorMsg = "User not authenticated with Supabase"
                Log.e("SupabaseSync", errorMsg)
                _lastSyncError.value = errorMsg
                return@launch
            }
            runCatching {
                supabaseClient.from("user_profiles").upsert(profileEntity.toDto())
            }.onSuccess {
                _lastSyncError.value = null
            }.onFailure { e ->
                Log.e("SupabaseSync", "Failed to push profile upsert", e)
                _lastSyncError.value = sanitizeSyncErrorMessage(e)
            }
        }
    }

    suspend fun clearLocalData() = withContext(Dispatchers.IO) {
        runCatching {
            database.communicationEventDao().deleteAllEvents()
            database.invoiceDao().deleteAllInvoices()
            database.clientDao().deleteAllClients()
            database.userProfileDao().deleteProfile()
            _hasCompletedInitialProfileSync.value = false
        }.onFailure { e ->
            Log.e("SupabaseSync", "Failed to clear local database", e)
        }
    }
}
