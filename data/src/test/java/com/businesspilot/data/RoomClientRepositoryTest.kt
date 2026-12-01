package com.businesspilot.data

import com.businesspilot.data.db.dao.ClientDao
import com.businesspilot.data.db.dao.CommunicationEventDao
import com.businesspilot.data.db.dao.InvoiceDao
import com.businesspilot.data.db.entity.ClientEntity
import com.businesspilot.data.db.entity.CommunicationEventEntity
import com.businesspilot.data.db.entity.InvoiceEntity
import com.businesspilot.data.db.entity.InvoiceWithClient
import com.businesspilot.data.repository.RoomClientRepository
import com.businesspilot.domain.model.ReminderTone
import com.businesspilot.domain.model.UserSettings
import com.businesspilot.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class RoomClientRepositoryTest {

    private class FakeClientDao : ClientDao {
        var clients = mutableListOf<ClientEntity>()
        override fun observeAllClients(): Flow<List<ClientEntity>> = flowOf(clients)
        override suspend fun getAllClients(): List<ClientEntity> = clients
        override suspend fun getClientById(clientId: String): ClientEntity? = clients.find { it.clientId == clientId }
        override suspend fun getClientCount(): Int = clients.size
        override suspend fun insertClient(client: ClientEntity) {
            clients.removeAll { it.clientId == client.clientId }
            clients.add(client)
        }
        override suspend fun insertClients(clients: List<ClientEntity>) { this.clients.addAll(clients) }
        override suspend fun deleteClientById(clientId: String) { clients.removeAll { it.clientId == clientId } }
        override suspend fun deleteAllClients() { clients.clear() }
    }

    private class FakeInvoiceDao : InvoiceDao {
        var invoices = mutableListOf<InvoiceEntity>()
        var clientMap = mutableMapOf<String, ClientEntity>()

        override fun observeAllInvoices(): Flow<List<InvoiceWithClient>> {
            val list = invoices.map { inv ->
                val client = clientMap[inv.clientId] ?: ClientEntity(inv.clientId, "Test Client")
                InvoiceWithClient(inv, client)
            }
            return flowOf(list)
        }

        override suspend fun getAllInvoices(): List<InvoiceEntity> = invoices

        override fun observeInvoicesForClient(clientId: String): Flow<List<InvoiceWithClient>> {
            val list = invoices.filter { it.clientId == clientId }.map { inv ->
                val client = clientMap[inv.clientId] ?: ClientEntity(inv.clientId, "Test Client")
                InvoiceWithClient(inv, client)
            }
            return flowOf(list)
        }

        override fun observeInvoiceById(invoiceId: String): Flow<InvoiceWithClient?> = flowOf(null)
        override suspend fun getInvoiceById(invoiceId: String): InvoiceEntity? = invoices.find { it.invoiceId == invoiceId }
        override suspend fun countInvoiceNumber(invoiceNumber: String, excludeInvoiceId: String?): Int = 0
        override suspend fun insertInvoice(invoice: InvoiceEntity) { invoices.add(invoice) }
        override suspend fun insertInvoices(invoices: List<InvoiceEntity>) { this.invoices.addAll(invoices) }
        override suspend fun updateInvoicePaidStatus(invoiceId: String, isPaid: Boolean) {}
        override suspend fun deleteInvoicesForClient(clientId: String) { invoices.removeAll { it.clientId == clientId } }
        override suspend fun deleteAllInvoices() { invoices.clear() }
    }

    private class FakeCommDao : CommunicationEventDao {
        var events = mutableListOf<CommunicationEventEntity>()
        override fun observeEventsForClient(clientId: String): Flow<List<CommunicationEventEntity>> =
            flowOf(events.filter { it.clientId == clientId })
        override fun observeEventsForInvoice(invoiceId: String): Flow<List<CommunicationEventEntity>> =
            flowOf(events.filter { it.invoiceId == invoiceId })
        override suspend fun getAllEvents(): List<CommunicationEventEntity> = events
        override suspend fun insertEvent(event: CommunicationEventEntity) { events.add(event) }
        override suspend fun insertEvents(events: List<CommunicationEventEntity>) { this.events.addAll(events) }
        override suspend fun getEventCountForInvoice(invoiceId: String): Int = events.count { it.invoiceId == invoiceId }
        override suspend fun deleteEventsForClient(clientId: String) { events.removeAll { it.clientId == clientId } }
        override suspend fun deleteAllEvents() { events.clear() }
    }

    private class FakeSettingsRepository : SettingsRepository {
        override fun observeSettings(): Flow<UserSettings> = flowOf(
            UserSettings(
                businessName = "Test Biz",
                senderName = "Test Sender",
                senderEmail = "sender@test.com",
                defaultCurrencySymbol = "₹",
                defaultReminderTone = ReminderTone.PROFESSIONAL,
                autoAttachSignature = true,
                overdueNotificationEnabled = true
            )
        )
        override suspend fun updateSettings(settings: UserSettings): Result<Unit> = Result.success(Unit)
    }

    private lateinit var clientDao: FakeClientDao
    private lateinit var invoiceDao: FakeInvoiceDao
    private lateinit var commDao: FakeCommDao
    private lateinit var settingsRepository: FakeSettingsRepository
    private lateinit var repository: RoomClientRepository

    @Before
    fun setUp() {
        clientDao = FakeClientDao()
        invoiceDao = FakeInvoiceDao()
        commDao = FakeCommDao()
        settingsRepository = FakeSettingsRepository()
        repository = RoomClientRepository(
            clientDao,
            invoiceDao,
            commDao,
            settingsRepository,
            syncManager = null
        )
    }

    @Test
    fun observeClients_calculatesOutstandingAndFormatsCurrencyWithCommas() = runTest {
        val client = ClientEntity(clientId = "c1", companyName = "Acme Corp", phone = "+123", email = "acme@test.com")
        clientDao.insertClient(client)
        invoiceDao.clientMap["c1"] = client

        val inv1 = InvoiceEntity(invoiceId = "i1", invoiceNumber = "Invoice #101", clientId = "c1", amount = 2500.0, dueDateEpochMillis = 1000L, isPaid = false)
        val inv2 = InvoiceEntity(invoiceId = "i2", invoiceNumber = "Invoice #102", clientId = "c1", amount = 1000.0, dueDateEpochMillis = 2000L, isPaid = true)
        invoiceDao.insertInvoice(inv1)
        invoiceDao.insertInvoice(inv2)

        val summaries = repository.observeClients().first()
        assertEquals(1, summaries.size)
        val summary = summaries.first()

        assertEquals("Acme Corp", summary.companyName)
        assertEquals(2, summary.totalInvoicesCount)
        assertEquals(2500.0, summary.outstandingAmount, 0.01)
        assertEquals("₹2,500", summary.formattedOutstandingAmount)
    }

    @Test
    fun observeClientProfile_appendsInvoiceNumberToCommEventTitle() = runTest {
        val client = ClientEntity(clientId = "c1", companyName = "Acme Corp")
        clientDao.insertClient(client)
        invoiceDao.clientMap["c1"] = client

        val inv = InvoiceEntity(invoiceId = "i1", invoiceNumber = "Invoice #113", clientId = "c1", amount = 500.0, dueDateEpochMillis = 1000L, isPaid = false)
        invoiceDao.insertInvoice(inv)

        val event = CommunicationEventEntity(
            eventId = "e1",
            invoiceId = "i1",
            clientId = "c1",
            tone = "PROFESSIONAL",
            title = "Professional reminder sent",
            messageBody = "Body"
        )
        commDao.insertEvent(event)

        val profile = repository.observeClientProfile("c1").first()
        assertEquals(1, profile.communicationHistory.size)
        assertEquals("Professional reminder sent · #113", profile.communicationHistory.first().title)
    }

    @Test
    fun updateClient_and_deleteClient_workInOrder() = runTest {
        val client = ClientEntity(clientId = "c1", companyName = "Acme Corp", phone = "+111", email = "old@acme.com")
        clientDao.insertClient(client)
        invoiceDao.clientMap["c1"] = client

        val inv = InvoiceEntity(invoiceId = "i1", invoiceNumber = "Invoice #101", clientId = "c1", amount = 100.0, dueDateEpochMillis = 1000L)
        invoiceDao.insertInvoice(inv)

        val event = CommunicationEventEntity(eventId = "e1", invoiceId = "i1", clientId = "c1", tone = "FIRM", title = "Reminder", messageBody = "B")
        commDao.insertEvent(event)

        // Update
        repository.updateClient("c1", "Acme Updated", "+222", "new@acme.com")
        val updatedClient = clientDao.getClientById("c1")
        assertEquals("Acme Updated", updatedClient?.companyName)
        assertEquals("+222", updatedClient?.phone)

        // Delete
        repository.deleteClient("c1")
        assertEquals(0, clientDao.getAllClients().size)
        assertEquals(0, invoiceDao.getAllInvoices().size)
        assertEquals(0, commDao.getAllEvents().size)
    }
}
