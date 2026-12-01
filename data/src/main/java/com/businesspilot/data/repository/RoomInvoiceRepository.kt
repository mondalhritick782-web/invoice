package com.businesspilot.data.repository

import com.businesspilot.data.db.dao.ClientDao
import com.businesspilot.data.db.dao.InvoiceDao
import com.businesspilot.data.db.entity.ClientEntity
import com.businesspilot.data.db.entity.InvoiceEntity
import com.businesspilot.data.sync.SupabaseSyncManager
import com.businesspilot.data.util.InvoiceStatusCalculator
import com.businesspilot.domain.model.InvoiceListItem
import com.businesspilot.domain.model.InvoiceStatus
import com.businesspilot.domain.model.NewInvoiceInput
import com.businesspilot.domain.repository.InvoiceRepository
import com.businesspilot.domain.repository.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext
import java.util.UUID

class RoomInvoiceRepository(
    private val invoiceDao: InvoiceDao,
    private val clientDao: ClientDao,
    private val settingsRepository: SettingsRepository,
    private val syncManager: SupabaseSyncManager? = null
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
                    statusBadgeText = badgeText,
                    dueDateEpochMillis = item.invoice.dueDateEpochMillis,
                    updatedAtEpochMillis = item.invoice.createdAtMillis
                )
            }
        }
    }

    override suspend fun getNextInvoiceNumber(): String = withContext(Dispatchers.IO) {
        val invoices = invoiceDao.getAllInvoices()
        val maxNum = invoices.mapNotNull { item ->
            item.invoiceNumber.replace("[^0-9]".toRegex(), "").toIntOrNull()
        }.maxOrNull() ?: 100
        return@withContext "Invoice #${maxNum + 1}"
    }

    override suspend fun isInvoiceNumberUsed(invoiceNumber: String, excludeInvoiceId: String?): Boolean = withContext(Dispatchers.IO) {
        val count = invoiceDao.countInvoiceNumber(invoiceNumber, excludeInvoiceId)
        return@withContext count > 0
    }

    override suspend fun addInvoice(input: NewInvoiceInput): Result<String> = withContext(Dispatchers.IO) {
        return@withContext try {
            val formattedNumber = if (input.invoiceNumber.startsWith("Invoice #")) {
                input.invoiceNumber
            } else {
                "Invoice #${input.invoiceNumber.removePrefix("#")}"
            }

            if (isInvoiceNumberUsed(formattedNumber)) {
                return@withContext Result.failure(Exception("Invoice number already exists. Please use a different number."))
            }

            var newClientCreated: ClientEntity? = null
            val targetClientId = if (input.clientId.isNullOrBlank() || input.clientId == "NEW_CLIENT") {
                val newClientId = UUID.randomUUID().toString()
                val newClient = ClientEntity(
                    clientId = newClientId,
                    companyName = input.clientName,
                    email = input.clientEmail,
                    phone = input.clientPhone
                )
                clientDao.insertClient(newClient)
                newClientCreated = newClient
                newClientId
            } else {
                input.clientId!!
            }

            val newInvoiceId = UUID.randomUUID().toString()

            val newInvoice = InvoiceEntity(
                invoiceId = newInvoiceId,
                invoiceNumber = formattedNumber,
                clientId = targetClientId,
                amount = input.amount,
                dueDateEpochMillis = input.dueDateEpochMillis,
                isPaid = false,
                notes = input.notes,
                currency = input.currency
            )

            invoiceDao.insertInvoice(newInvoice)

            // Write-through sync to Supabase
            newClientCreated?.let { syncManager?.pushClientUpsert(it) }
            syncManager?.pushInvoiceUpsert(newInvoice)

            Result.success(formattedNumber)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updateInvoiceStatus(invoiceId: String, status: InvoiceStatus): Result<Unit> = withContext(Dispatchers.IO) {
        return@withContext try {
            val isPaid = (status == InvoiceStatus.PAID)
            invoiceDao.updateInvoicePaidStatus(invoiceId, isPaid)
            val updatedInvoice = invoiceDao.getInvoiceById(invoiceId)
            updatedInvoice?.let { syncManager?.pushInvoiceUpsert(it) }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
