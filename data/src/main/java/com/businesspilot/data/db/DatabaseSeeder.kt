package com.businesspilot.data.db

import com.businesspilot.data.db.entity.ClientEntity
import com.businesspilot.data.db.entity.CommunicationEventEntity
import com.businesspilot.data.db.entity.InvoiceEntity
import java.util.concurrent.TimeUnit

class DatabaseSeeder(
    private val database: AppDatabase
) {
    suspend fun seedIfNeeded() {
        if (database.clientDao().getClientCount() == 0) {
            val now = System.currentTimeMillis()
            val dayInMillis = TimeUnit.DAYS.toMillis(1)

            val clients = listOf(
                ClientEntity(
                    clientId = "client_abc",
                    companyName = "ABC Studio",
                    contactPerson = "John",
                    email = "john@example.com"
                ),
                ClientEntity(
                    clientId = "client_pixel",
                    companyName = "Pixel Labs",
                    contactPerson = "Sam Wilson",
                    email = "sam@pixel.com"
                ),
                ClientEntity(
                    clientId = "client_nova",
                    companyName = "Nova Media",
                    contactPerson = "Alex Vance",
                    email = "alex@novamedia.com"
                ),
                ClientEntity(
                    clientId = "client_craft",
                    companyName = "Craft Co",
                    contactPerson = "Jane Smith",
                    email = "jane@craftco.com"
                )
            )

            val invoices = listOf(
                InvoiceEntity(
                    invoiceId = "104",
                    invoiceNumber = "Invoice #104",
                    clientId = "client_abc",
                    amount = 1200.0,
                    dueDateEpochMillis = now - (12 * dayInMillis),
                    isPaid = false,
                    notes = "Q3 Branding Work"
                ),
                InvoiceEntity(
                    invoiceId = "108",
                    invoiceNumber = "Invoice #108",
                    clientId = "client_pixel",
                    amount = 800.0,
                    dueDateEpochMillis = now + dayInMillis,
                    isPaid = false,
                    notes = "Website Maintenance"
                ),
                InvoiceEntity(
                    invoiceId = "109",
                    invoiceNumber = "Invoice #109",
                    clientId = "client_nova",
                    amount = 500.0,
                    dueDateEpochMillis = now - (5 * dayInMillis),
                    isPaid = false,
                    notes = "Social Media Assets"
                ),
                InvoiceEntity(
                    invoiceId = "102",
                    invoiceNumber = "Invoice #102",
                    clientId = "client_abc",
                    amount = 2400.0,
                    dueDateEpochMillis = now - (30 * dayInMillis),
                    isPaid = true,
                    notes = "Initial retainer"
                ),
                InvoiceEntity(
                    invoiceId = "110",
                    invoiceNumber = "Invoice #110",
                    clientId = "client_craft",
                    amount = 1650.0,
                    dueDateEpochMillis = now + (14 * dayInMillis),
                    isPaid = false,
                    notes = "Packaging Design"
                )
            )

            val events = listOf(
                CommunicationEventEntity(
                    eventId = "evt_1",
                    invoiceId = "104",
                    clientId = "client_abc",
                    tone = "FRIENDLY",
                    title = "First reminder sent",
                    messageBody = "First reminder email sent to John.",
                    timestampMillis = now - (10 * dayInMillis)
                ),
                CommunicationEventEntity(
                    eventId = "evt_2",
                    invoiceId = "104",
                    clientId = "client_abc",
                    tone = "PROFESSIONAL",
                    title = "Second reminder sent",
                    messageBody = "Second follow-up email sent.",
                    timestampMillis = now - (3 * dayInMillis)
                ),
                CommunicationEventEntity(
                    eventId = "evt_3",
                    invoiceId = "104",
                    clientId = "client_abc",
                    tone = "INFO",
                    title = "Client replied",
                    messageBody = "Client promised payment by end of week.",
                    timestampMillis = now - (2 * dayInMillis)
                )
            )

            database.clientDao().insertClients(clients)
            database.invoiceDao().insertInvoices(invoices)
            database.communicationEventDao().insertEvents(events)
        }
    }
}
