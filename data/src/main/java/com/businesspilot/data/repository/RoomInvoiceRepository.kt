package com.businesspilot.data.repository

import com.businesspilot.data.db.dao.ClientDao
import com.businesspilot.data.db.dao.InvoiceDao
import com.businesspilot.data.db.entity.ClientEntity
import com.businesspilot.data.db.entity.InvoiceEntity
import com.businesspilot.data.util.InvoiceStatusCalculator
import com.businesspilot.domain.model.InvoiceListItem
import com.businesspilot.domain.model.NewInvoiceInput
import com.businesspilot.domain.repository.InvoiceRepository
import com.businesspilot.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.util.UUID

class RoomInvoiceRepository(
    private val invoiceDao: InvoiceDao,
    private val clientDao: ClientDao,
    private val settingsRepository: SettingsRepository
) : InvoiceRepository {

    override fun observeInvoices(): Flow<List<InvoiceListItem>> {
        return combine(
            invoiceDao.observeAllInvoices(),
            settingsRepository.observeSettings()
        ) { rawInvoices, settings ->
            val currencySymbol = InvoiceStatusCalculator.parseCurrencySymbol(settings.defaultCurrencySymbol)

            rawInvoices.map { item ->
                val (status, badgeText) = InvoiceStatusCalculator.computeInvoiceStatus(
                    dueDateEpochMillis = item.invoice.dueDateEpochMillis,
                    isPaid = item.invoice.isPaid
                )

                val formattedAmount = "$currencySymbol${item.invoice.amount.toInt()}"

                InvoiceListItem(
                    invoiceId = item.invoice.invoiceId,
                    invoiceNumber = item.invoice.invoiceNumber,
                    clientId = item.client.clientId,
                    clientName = item.client.companyName,
                    formattedAmount = formattedAmount,
                    status = status,
                    statusBadgeText = badgeText
                )
            }
        }
    }

    override suspend fun addInvoice(input: NewInvoiceInput): Result<String> {
        return try {
            val targetClientId = if (input.clientId.isNullOrBlank() || input.clientId == "NEW_CLIENT") {
                val newClientId = "client_${UUID.randomUUID().toString().take(8)}"
                val newClient = ClientEntity(
                    clientId = newClientId,
                    companyName = input.clientName,
                    contactPerson = input.clientContactName,
                    email = input.clientEmail
                )
                clientDao.insertClient(newClient)
                newClientId
            } else {
                input.clientId!!
            }

            val newInvoiceId = input.invoiceNumber.replace("[^0-9]".toRegex(), "").ifEmpty { (111..999).random().toString() }
            val formattedNumber = if (input.invoiceNumber.startsWith("Invoice #")) {
                input.invoiceNumber
            } else {
                "Invoice #${input.invoiceNumber.removePrefix("#")}"
            }

            val newInvoice = InvoiceEntity(
                invoiceId = newInvoiceId,
                invoiceNumber = formattedNumber,
                clientId = targetClientId,
                amount = input.amount,
                dueDateEpochMillis = input.dueDateEpochMillis,
                isPaid = false,
                notes = input.notes
            )

            invoiceDao.insertInvoice(newInvoice)
            Result.success(formattedNumber)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
