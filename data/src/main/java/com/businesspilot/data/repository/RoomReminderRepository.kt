package com.businesspilot.data.repository

import com.businesspilot.data.db.dao.CommunicationEventDao
import com.businesspilot.data.db.dao.InvoiceDao
import com.businesspilot.data.db.entity.CommunicationEventEntity
import com.businesspilot.data.generator.CurrencyReminderTemplateEngine
import com.businesspilot.data.sync.SupabaseSyncManager
import com.businesspilot.data.util.InvoiceStatusCalculator
import com.businesspilot.domain.model.CommunicationEvent
import com.businesspilot.domain.model.GeneratedReminder
import com.businesspilot.domain.model.InvoiceDetail
import com.businesspilot.domain.model.InvoiceStatus
import com.businesspilot.domain.model.ReminderTone
import com.businesspilot.domain.repository.ReminderRepository
import com.businesspilot.domain.repository.SettingsRepository
import com.businesspilot.domain.repository.UserProfileRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class RoomReminderRepository(
    private val invoiceDao: InvoiceDao,
    private val communicationEventDao: CommunicationEventDao,
    private val settingsRepository: SettingsRepository,
    private val userProfileRepository: UserProfileRepository? = null,
    private val templateEngine: CurrencyReminderTemplateEngine = CurrencyReminderTemplateEngine(),
    private val syncManager: SupabaseSyncManager? = null
) : ReminderRepository {

    private val dateFormat = SimpleDateFormat("dd MMMM", Locale.US)

    override fun observeInvoiceDetail(invoiceId: String): Flow<InvoiceDetail> {
        return combine(
            invoiceDao.observeInvoiceById(invoiceId),
            settingsRepository.observeSettings()
        ) { item, settings ->
            val symbol = InvoiceStatusCalculator.parseCurrencySymbol(settings.defaultCurrencySymbol)

            if (item != null) {
                val (status, _) = InvoiceStatusCalculator.computeInvoiceStatus(
                    dueDateEpochMillis = item.invoice.dueDateEpochMillis,
                    isPaid = item.invoice.isPaid
                )

                val nowMillis = System.currentTimeMillis()
                val diffMillis = nowMillis - item.invoice.dueDateEpochMillis
                val daysOverdue = if (diffMillis > 0) {
                    java.util.concurrent.TimeUnit.MILLISECONDS.toDays(diffMillis).toInt().coerceAtLeast(1)
                } else {
                    0
                }

                InvoiceDetail(
                    invoiceId = item.invoice.invoiceId,
                    invoiceNumber = item.invoice.invoiceNumber,
                    clientId = item.client.clientId,
                    clientName = item.client.companyName,
                    clientContactName = item.client.contactPerson,
                    clientEmail = item.client.email,
                    clientPhone = item.client.phone,
                    formattedAmount = "$symbol${item.invoice.amount.toInt()}",
                    amount = item.invoice.amount,
                    currency = item.invoice.currency,
                    dueDateFormatted = dateFormat.format(Date(item.invoice.dueDateEpochMillis)),
                    daysOverdue = daysOverdue,
                    status = status
                )
            } else {
                InvoiceDetail(
                    invoiceId = invoiceId,
                    invoiceNumber = "Invoice #$invoiceId",
                    clientId = "client_unknown",
                    clientName = "Unknown Client",
                    clientContactName = "Client",
                    clientEmail = "contact@client.com",
                    formattedAmount = "${symbol}0",
                    amount = 0.0,
                    currency = "USD",
                    dueDateFormatted = "N/A",
                    daysOverdue = 0,
                    status = InvoiceStatus.UNPAID
                )
            }
        }
    }

    override suspend fun generateReminder(invoiceId: String, tone: ReminderTone): Result<GeneratedReminder> {
        return try {
            val detail = observeInvoiceDetail(invoiceId).first()
            val settings = settingsRepository.observeSettings().first()
            val userProfile = userProfileRepository?.observeProfile()?.firstOrNull()
            templateEngine.generate(detail, tone, settings, userProfile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun markReminderAsSent(invoiceId: String, tone: ReminderTone, finalMessage: String): Result<Unit> = withContext(Dispatchers.IO) {
        return@withContext try {
            val invoiceEntity = invoiceDao.getInvoiceById(invoiceId)
            val clientId = invoiceEntity?.clientId ?: "client_unknown"

            val event = CommunicationEventEntity(
                eventId = UUID.randomUUID().toString(),
                invoiceId = invoiceId,
                clientId = clientId,
                tone = tone.name,
                title = "${tone.displayName} reminder sent",
                messageBody = finalMessage,
                timestampMillis = System.currentTimeMillis()
            )

            communicationEventDao.insertEvent(event)
            syncManager?.pushCommunicationEventUpsert(event)

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun observeCommunicationHistory(invoiceId: String): Flow<List<CommunicationEvent>> {
        return communicationEventDao.observeEventsForInvoice(invoiceId).map { entities ->
            entities.map { entity ->
                CommunicationEvent(
                    eventId = entity.eventId,
                    title = entity.title,
                    formattedDate = dateFormat.format(Date(entity.timestampMillis))
                )
            }
        }
    }

    override suspend fun updateInvoiceStatus(invoiceId: String, isPaid: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        return@withContext try {
            invoiceDao.updateInvoicePaidStatus(invoiceId, isPaid)
            val updated = invoiceDao.getInvoiceById(invoiceId)
            updated?.let { syncManager?.pushInvoiceUpsert(it) }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
