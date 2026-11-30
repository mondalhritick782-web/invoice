package com.businesspilot.data.repository

import com.businesspilot.data.db.dao.ClientDao
import com.businesspilot.data.db.dao.CommunicationEventDao
import com.businesspilot.data.db.dao.InvoiceDao
import com.businesspilot.data.util.InvoiceStatusCalculator
import com.businesspilot.domain.model.ClientPaymentHistoryItem
import com.businesspilot.domain.model.ClientProfile
import com.businesspilot.domain.model.ClientSummary
import com.businesspilot.domain.model.CommunicationEvent
import com.businesspilot.domain.repository.ClientRepository
import com.businesspilot.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class RoomClientRepository(
    private val clientDao: ClientDao,
    private val invoiceDao: InvoiceDao,
    private val communicationEventDao: CommunicationEventDao,
    private val settingsRepository: SettingsRepository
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

                ClientSummary(
                    clientId = client.clientId,
                    companyName = client.companyName,
                    contactPerson = client.contactPerson,
                    email = client.email,
                    totalInvoicesCount = totalCount,
                    formattedOutstandingAmount = "$symbol${outstandingSum.toInt()}"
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
                email = "contact@client.com",
                totalInvoicesCount = clientInvoices.size,
                formattedOutstandingAmount = "${symbol}0"
            )

            val paymentHistory = clientInvoices.map { item ->
                val (status, _) = InvoiceStatusCalculator.computeInvoiceStatus(
                    dueDateEpochMillis = item.invoice.dueDateEpochMillis,
                    isPaid = item.invoice.isPaid
                )

                ClientPaymentHistoryItem(
                    invoiceId = item.invoice.invoiceId,
                    invoiceNumber = item.invoice.invoiceNumber,
                    formattedDate = dateFormat.format(Date(item.invoice.dueDateEpochMillis)),
                    formattedAmount = "$symbol${item.invoice.amount.toInt()}",
                    status = status
                )
            }

            val commHistory = events.map { event ->
                CommunicationEvent(
                    eventId = event.eventId,
                    title = event.title,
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
}
