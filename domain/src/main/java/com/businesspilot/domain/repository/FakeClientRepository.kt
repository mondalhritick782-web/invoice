package com.businesspilot.domain.repository

import com.businesspilot.domain.model.ClientPaymentHistoryItem
import com.businesspilot.domain.model.ClientProfile
import com.businesspilot.domain.model.ClientSummary
import com.businesspilot.domain.model.CommunicationEvent
import com.businesspilot.domain.model.InvoiceStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeClientRepository : ClientRepository {

    private val clients = MutableStateFlow(
        listOf(
            ClientSummary(
                clientId = "client_abc",
                companyName = "ABC Studio",
                contactPerson = "John",
                email = "john@example.com",
                totalInvoicesCount = 12,
                formattedOutstandingAmount = "$2,400",
                phone = "+15550199",
                outstandingAmount = 2400.0
            ),
            ClientSummary(
                clientId = "client_pixel",
                companyName = "Pixel Labs",
                contactPerson = "Sam Wilson",
                email = "sam@pixel.com",
                totalInvoicesCount = 5,
                formattedOutstandingAmount = "$800",
                phone = "+15550198",
                outstandingAmount = 800.0
            )
        )
    )

    private val profiles = MutableStateFlow(
        mapOf(
            "client_abc" to ClientProfile(
                summary = ClientSummary(
                    clientId = "client_abc",
                    companyName = "ABC Studio",
                    contactPerson = "John",
                    email = "john@example.com",
                    totalInvoicesCount = 12,
                    formattedOutstandingAmount = "$2,400",
                    phone = "+15550199",
                    outstandingAmount = 2400.0
                ),
                paymentHistory = listOf(
                    ClientPaymentHistoryItem(
                        invoiceId = "101",
                        invoiceNumber = "Invoice #101",
                        formattedDate = "Oct 10, 2026",
                        formattedAmount = "$2,400",
                        status = InvoiceStatus.PAID
                    ),
                    ClientPaymentHistoryItem(
                        invoiceId = "102",
                        invoiceNumber = "Invoice #102",
                        formattedDate = "Oct 14, 2026",
                        formattedAmount = "$2,400",
                        status = InvoiceStatus.PAID
                    ),
                    ClientPaymentHistoryItem(
                        invoiceId = "103",
                        invoiceNumber = "Invoice #103",
                        formattedDate = "Oct 28, 2026",
                        formattedAmount = "$2,400",
                        status = InvoiceStatus.OVERDUE
                    )
                ),
                communicationHistory = listOf(
                    CommunicationEvent(
                        eventId = "evt_1",
                        title = "First reminder sent · #101",
                        formattedDate = "Oct 10, 2026"
                    ),
                    CommunicationEvent(
                        eventId = "evt_2",
                        title = "Second reminder sent · #102",
                        formattedDate = "Oct 17, 2026"
                    ),
                    CommunicationEvent(
                        eventId = "evt_3",
                        title = "Client replied · #103",
                        formattedDate = "Oct 18, 2026"
                    )
                )
            )
        )
    )

    override fun observeClientProfile(clientId: String): Flow<ClientProfile> {
        return profiles.map { map ->
            map[clientId] ?: ClientProfile(
                summary = ClientSummary(
                    clientId = clientId,
                    companyName = "ABC Studio",
                    contactPerson = "John",
                    email = "john@example.com",
                    totalInvoicesCount = 12,
                    formattedOutstandingAmount = "$2,400",
                    phone = "+15550199",
                    outstandingAmount = 2400.0
                ),
                paymentHistory = listOf(
                    ClientPaymentHistoryItem("101", "Invoice #101", "Oct 10, 2026", "$2,400", InvoiceStatus.PAID),
                    ClientPaymentHistoryItem("102", "Invoice #102", "Oct 14, 2026", "$2,400", InvoiceStatus.PAID),
                    ClientPaymentHistoryItem("103", "Invoice #103", "Oct 28, 2026", "$2,400", InvoiceStatus.OVERDUE)
                ),
                communicationHistory = listOf(
                    CommunicationEvent("evt_1", "First reminder sent · #101", "Oct 10, 2026"),
                    CommunicationEvent("evt_2", "Second reminder sent · #102", "Oct 17, 2026"),
                    CommunicationEvent("evt_3", "Client replied · #103", "Oct 18, 2026")
                )
            )
        }
    }

    override fun observeClients(): Flow<List<ClientSummary>> {
        return clients
    }

    override suspend fun addClient(name: String, phone: String, email: String): Result<String> {
        val newId = "client_${System.currentTimeMillis()}"
        val newSummary = ClientSummary(
            clientId = newId,
            companyName = name,
            email = email,
            phone = phone,
            totalInvoicesCount = 0,
            formattedOutstandingAmount = "$0",
            outstandingAmount = 0.0
        )
        clients.value = clients.value + newSummary
        return Result.success(newId)
    }

    override suspend fun updateClient(
        clientId: String,
        companyName: String,
        phone: String,
        email: String
    ): Result<Unit> {
        clients.value = clients.value.map { client ->
            if (client.clientId == clientId) {
                client.copy(companyName = companyName, phone = phone, email = email)
            } else client
        }
        val currentProfile = profiles.value[clientId]
        if (currentProfile != null) {
            val updatedSummary = currentProfile.summary.copy(companyName = companyName, phone = phone, email = email)
            profiles.value = profiles.value + (clientId to currentProfile.copy(summary = updatedSummary))
        }
        return Result.success(Unit)
    }

    override suspend fun deleteClient(clientId: String): Result<Unit> {
        clients.value = clients.value.filterNot { it.clientId == clientId }
        profiles.value = profiles.value - clientId
        return Result.success(Unit)
    }
}
