package com.businesspilot.data.repository

import com.businesspilot.data.db.dao.CommunicationEventDao
import com.businesspilot.data.db.dao.InvoiceDao
import com.businesspilot.data.db.entity.CommunicationEventEntity
import com.businesspilot.data.generator.AiReminderGenerator
import com.businesspilot.data.generator.TemplateAiReminderGenerator
import com.businesspilot.data.util.InvoiceStatusCalculator
import com.businesspilot.domain.model.GeneratedReminder
import com.businesspilot.domain.model.InvoiceDetail
import com.businesspilot.domain.model.InvoiceStatus
import com.businesspilot.domain.model.ReminderTone
import com.businesspilot.domain.repository.ReminderRepository
import com.businesspilot.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class RoomReminderRepository(
    private val invoiceDao: InvoiceDao,
    private val communicationEventDao: CommunicationEventDao,
    private val settingsRepository: SettingsRepository,
    private val aiReminderGenerator: AiReminderGenerator = TemplateAiReminderGenerator()
) : ReminderRepository {

    private val dateFormat = SimpleDateFormat("dd MMMM", Locale.US)

    override fun observeInvoiceDetail(invoiceId: String): Flow<InvoiceDetail> {
        return invoiceDao.observeInvoiceById(invoiceId).map { item ->
            if (item != null) {
                val (status, _) = InvoiceStatusCalculator.computeInvoiceStatus(
                    dueDateEpochMillis = item.invoice.dueDateEpochMillis,
                    isPaid = item.invoice.isPaid
                )

                val diffMillis = System.currentTimeMillis() - item.invoice.dueDateEpochMillis
                val daysOverdue = (diffMillis / (1000 * 60 * 60 * 24)).toInt().coerceAtLeast(0)

                InvoiceDetail(
                    invoiceId = item.invoice.invoiceId,
                    invoiceNumber = item.invoice.invoiceNumber,
                    clientId = item.client.clientId,
                    clientName = item.client.companyName,
                    clientContactName = item.client.contactPerson,
                    clientEmail = item.client.email,
                    formattedAmount = "$${item.invoice.amount.toInt()}",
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
                    formattedAmount = "$0",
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
            aiReminderGenerator.generate(detail, tone, settings)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun markReminderAsSent(invoiceId: String, tone: ReminderTone, finalMessage: String): Result<Unit> {
        return try {
            val invoiceEntity = invoiceDao.getInvoiceById(invoiceId)
            val clientId = invoiceEntity?.clientId ?: "client_unknown"

            val event = CommunicationEventEntity(
                eventId = "evt_${UUID.randomUUID().toString().take(8)}",
                invoiceId = invoiceId,
                clientId = clientId,
                tone = tone.name,
                title = "${tone.displayName} reminder sent",
                messageBody = finalMessage,
                timestampMillis = System.currentTimeMillis()
            )

            communicationEventDao.insertEvent(event)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
