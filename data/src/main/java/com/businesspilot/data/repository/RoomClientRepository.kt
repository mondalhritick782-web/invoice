package com.businesspilot.data.repository

import com.businesspilot.data.db.dao.ClientDao
import com.businesspilot.data.db.dao.CommunicationEventDao
import com.businesspilot.data.db.dao.InvoiceDao
import com.businesspilot.data.db.entity.ClientEntity
import com.businesspilot.data.sync.SupabaseSyncManager
import com.businesspilot.data.util.InvoiceStatusCalculator
import com.businesspilot.domain.model.ClientPaymentHistoryItem
import com.businesspilot.domain.model.ClientProfile
import com.businesspilot.domain.model.ClientSummary
import com.businesspilot.domain.model.CommunicationEvent
import com.businesspilot.domain.repository.ClientRepository
import com.businesspilot.domain.repository.SettingsRepository
import com.businesspilot.domain.util.CurrencyFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class RoomClientRepository(
    private val clientDao: ClientDao,
    private val invoiceDao: InvoiceDao,
    private val communicationEventDao: CommunicationEventDao,
    private val settingsRepository: SettingsRepository,
    private val syncManager: SupabaseSyncManager? = null
) : ClientRepository {

    private val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.US)

    override fun observeClients(): Flow<List<ClientSummary>> {
        return combine(
            clientDao.observeAllClients(),
            invoiceDao.observeAllInvoices(),
            settingsRepository.observeSettings()
        ) { clients, invoices, settings ->
            val symbol = InvoiceStatusCalculator.parseCurrencySymbol(settings.defaultCurrencySymbol)

            clients.map { client ->
                val clientInvoices = invoices.filter { it.client.clientId == client.clientId }
                val totalCount = clientInvoices.size
                val outstandingSum = clientInvoices
                    .filter { !it.invoice.isPaid }
                    .sumOf { it.invoice.amount }

                val formattedSum = CurrencyFormatter.formatCurrencyString("$symbol${outstandingSum.toInt()}")

                ClientSummary(
                    clientId = client.clientId,
                    companyName = client.companyName,
                    contactPerson = client.contactPerson,
                    email = client.email,
                    phone = client.phone,
                    totalInvoicesCount = totalCount,
                    formattedOutstandingAmount = formattedSum,
                    outstandingAmount = outstandingSum
                )
            }
        }
    }

    override fun observeClientProfile(clientId: String): Flow<ClientProfile> {
        return combine(
            observeClients(),
            invoiceDao.observeInvoicesForClient(clientId),
            communicationEventDao.observeEventsForClient(clientId),
            settingsRepository.observeSettings()
        ) { clientsList, clientInvoices, events, settings ->
            val symbol = InvoiceStatusCalculator.parseCurrencySymbol(settings.defaultCurrencySymbol)

            val summary = clientsList.find { it.clientId == clientId } ?: ClientSummary(
                clientId = clientId,
                companyName = "Client",
                contactPerson = "Contact",
                email = "",
                phone = "",
                totalInvoicesCount = clientInvoices.size,
                formattedOutstandingAmount = CurrencyFormatter.formatCurrencyString("${symbol}0"),
                outstandingAmount = 0.0
            )

            val paymentHistory = clientInvoices.map { item ->
                val (status, _) = InvoiceStatusCalculator.computeInvoiceStatus(
                    dueDateEpochMillis = item.invoice.dueDateEpochMillis,
                    isPaid = item.invoice.isPaid
                )

                val formattedAmount = CurrencyFormatter.formatCurrencyString("$symbol${item.invoice.amount.toInt()}")

                ClientPaymentHistoryItem(
                    invoiceId = item.invoice.invoiceId,
                    invoiceNumber = item.invoice.invoiceNumber,
                    formattedDate = dateFormat.format(Date(item.invoice.dueDateEpochMillis)),
                    formattedAmount = formattedAmount,
                    status = status
                )
            }

            val commHistory = events.map { event ->
                val inv = clientInvoices.find { it.invoice.invoiceId == event.invoiceId }
                val title = if (inv != null) {
                    val rawNum = inv.invoice.invoiceNumber
                    val cleanNum = if (rawNum.startsWith("Invoice #", ignoreCase = true)) {
                        "#" + rawNum.substringAfter("#").trim()
                    } else if (!rawNum.startsWith("#")) {
                        "#$rawNum"
                    } else {
                        rawNum
                    }
                    if (event.title.contains(cleanNum)) {
                        event.title
                    } else {
                        "${event.title} · $cleanNum"
                    }
                } else {
                    event.title
                }

                CommunicationEvent(
                    eventId = event.eventId,
                    title = title,
                    formattedDate = dateFormat.format(Date(event.timestampMillis))
                )
            }

            ClientProfile(
                summary = summary,
                paymentHistory = paymentHistory,
                communicationHistory = commHistory
            )
        }
    }

    override suspend fun addClient(name: String, phone: String, email: String): Result<String> = withContext(Dispatchers.IO) {
        return@withContext try {
            val newClientId = UUID.randomUUID().toString()
            val newClient = ClientEntity(
                clientId = newClientId,
                companyName = name,
                email = email,
                phone = phone
            )
            clientDao.insertClient(newClient)
            syncManager?.pushClientUpsert(newClient)
            Result.success(newClientId)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updateClient(
        clientId: String,
        companyName: String,
        phone: String,
        email: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        return@withContext try {
            val existing = clientDao.getClientById(clientId)
                ?: return@withContext Result.failure(Exception("Client not found"))

            val updated = existing.copy(
                companyName = companyName,
                phone = phone,
                email = email
            )
            clientDao.insertClient(updated)
            syncManager?.pushClientUpsert(updated)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteClient(clientId: String): Result<Unit> = withContext(Dispatchers.IO) {
        return@withContext try {
            communicationEventDao.deleteEventsForClient(clientId)
            invoiceDao.deleteInvoicesForClient(clientId)
            clientDao.deleteClientById(clientId)
            syncManager?.pushClientDelete(clientId)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
