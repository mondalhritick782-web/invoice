package com.businesspilot.data

import com.businesspilot.data.db.dao.InvoiceDao
import com.businesspilot.data.db.entity.ClientEntity
import com.businesspilot.data.db.entity.InvoiceEntity
import com.businesspilot.data.db.entity.InvoiceWithClient
import com.businesspilot.data.repository.RoomDashboardRepository
import com.businesspilot.domain.model.InvoiceStatus
import com.businesspilot.domain.model.ReminderTone
import com.businesspilot.domain.model.UserSettings
import com.businesspilot.domain.repository.SettingsRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalCoroutinesApi::class)
class RoomDashboardRepositoryTest {

    private val now = System.currentTimeMillis()
    private val dayInMillis = TimeUnit.DAYS.toMillis(1)

    private val sampleClient = ClientEntity(
        clientId = "c1",
        companyName = "ABC Studio",
        contactPerson = "John",
        email = "john@example.com"
    )

    private val fakeSettingsRepo = object : SettingsRepository {
        override fun observeSettings(): Flow<UserSettings> = flowOf(
            UserSettings(
                businessName = "ABC Studio",
                senderName = "John",
                senderEmail = "john@example.com",
                defaultCurrencySymbol = "$ USD",
                defaultReminderTone = ReminderTone.PROFESSIONAL,
                autoAttachSignature = true,
                overdueNotificationEnabled = true
            )
        )

        override suspend fun updateSettings(settings: UserSettings): Result<Unit> = Result.success(Unit)
    }

    @Test
    fun getDashboardSummary_aggregatesTotalsAndOldestOverdueCorrectly() = runTest {
        val invoices = listOf(
            InvoiceWithClient(
                invoice = InvoiceEntity("1", "Invoice #1", "c1", 1000.0, now - (10 * dayInMillis), isPaid = false),
                client = sampleClient
            ),
            InvoiceWithClient(
                invoice = InvoiceEntity("2", "Invoice #2", "c1", 500.0, now + (1 * dayInMillis), isPaid = false),
                client = sampleClient
            ),
            InvoiceWithClient(
                invoice = InvoiceEntity("3", "Invoice #3", "c1", 2000.0, now - (30 * dayInMillis), isPaid = true),
                client = sampleClient
            )
        )

        val fakeInvoiceDao = object : InvoiceDao {
            override fun observeAllInvoices(): Flow<List<InvoiceWithClient>> = flowOf(invoices)
            override fun observeInvoicesForClient(clientId: String): Flow<List<InvoiceWithClient>> = flowOf(emptyList())
            override fun observeInvoiceById(invoiceId: String): Flow<InvoiceWithClient?> = flowOf(null)
            override suspend fun getInvoiceById(invoiceId: String): InvoiceEntity? = null
            override suspend fun getAllInvoices(): List<InvoiceEntity> = emptyList()
            override suspend fun countInvoiceNumber(invoiceNumber: String, excludeInvoiceId: String?): Int = 0
            override suspend fun insertInvoice(invoice: InvoiceEntity) {}
            override suspend fun insertInvoices(invoices: List<InvoiceEntity>) {}
            override suspend fun updateInvoicePaidStatus(invoiceId: String, isPaid: Boolean) {}
            override suspend fun deleteAllInvoices() {}
        }

        val dashboardRepo = RoomDashboardRepository(fakeInvoiceDao, fakeSettingsRepo)
        val summary = dashboardRepo.getDashboardSummary().first()

        assertEquals("$1,500", summary.outstandingAmount)
        assertEquals("$1,000", summary.overdueAmount)
        assertEquals("$500", summary.dueSoonAmount)
        assertEquals("$2,000", summary.paidAmount)
        assertEquals("1", summary.oldestOverdueInvoiceId)
        assertEquals(3, summary.activities.size)
        assertEquals(InvoiceStatus.OVERDUE, summary.activities[0].status)
    }
}
