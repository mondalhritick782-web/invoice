package com.businesspilot.domain.repository

import com.businesspilot.domain.model.InvoiceListItem
import com.businesspilot.domain.model.InvoiceStatus
import com.businesspilot.domain.model.NewInvoiceInput
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class FakeInvoiceRepository : InvoiceRepository {

    private val now = System.currentTimeMillis()
    private val dayMs = 86_400_000L

    private val invoices = MutableStateFlow(
        listOf(
            InvoiceListItem(
                invoiceId = "104",
                invoiceNumber = "Invoice #104",
                clientId = "client_abc",
                clientName = "ABC Studio",
                formattedAmount = "$1,200",
                status = InvoiceStatus.OVERDUE,
                statusBadgeText = "12d Overdue",
                dueDateEpochMillis = now - (12 * dayMs),
                updatedAtEpochMillis = 1000L
            ),
            InvoiceListItem(
                invoiceId = "108",
                invoiceNumber = "Invoice #108",
                clientId = "client_pixel",
                clientName = "Pixel Labs",
                formattedAmount = "$800",
                status = InvoiceStatus.DUE_SOON,
                statusBadgeText = "Due Tomorrow",
                dueDateEpochMillis = now + (1 * dayMs),
                updatedAtEpochMillis = 2000L
            ),
            InvoiceListItem(
                invoiceId = "109",
                invoiceNumber = "Invoice #109",
                clientId = "client_nova",
                clientName = "Nova Media",
                formattedAmount = "$500",
                status = InvoiceStatus.OVERDUE,
                statusBadgeText = "5d Overdue",
                dueDateEpochMillis = now - (5 * dayMs),
                updatedAtEpochMillis = 3000L
            ),
            InvoiceListItem(
                invoiceId = "102",
                invoiceNumber = "Invoice #102",
                clientId = "client_abc",
                clientName = "ABC Studio",
                formattedAmount = "$2,400",
                status = InvoiceStatus.PAID,
                statusBadgeText = "Paid",
                dueDateEpochMillis = now - (20 * dayMs),
                updatedAtEpochMillis = 5000L
            ),
            InvoiceListItem(
                invoiceId = "110",
                invoiceNumber = "Invoice #110",
                clientId = "client_craft",
                clientName = "Craft Co",
                formattedAmount = "$1,650",
                status = InvoiceStatus.UNPAID,
                statusBadgeText = "Unpaid",
                dueDateEpochMillis = now + (5 * dayMs),
                updatedAtEpochMillis = 4000L
            )
        )
    )

    override fun observeInvoices(): Flow<List<InvoiceListItem>> {
        return invoices.asStateFlow()
    }

    override suspend fun getNextInvoiceNumber(): String {
        val currentList = invoices.value
        val maxNum = currentList.mapNotNull { item ->
            val digits = item.invoiceNumber.replace("[^0-9]".toRegex(), "").toIntOrNull()
            digits
        }.maxOrNull() ?: 100
        return "Invoice #${maxNum + 1}"
    }

    override suspend fun isInvoiceNumberUsed(invoiceNumber: String, excludeInvoiceId: String?): Boolean {
        val trimmed = invoiceNumber.trim()
        return invoices.value.any { item ->
            item.invoiceNumber.trim().equals(trimmed, ignoreCase = true) && item.invoiceId != excludeInvoiceId
        }
    }

    override suspend fun addInvoice(input: NewInvoiceInput): Result<String> {
        if (isInvoiceNumberUsed(input.invoiceNumber)) {
            return Result.failure(Exception("Invoice number already exists. Please use a different number."))
        }
        val newId = input.invoiceNumber.replace("[^0-9]".toRegex(), "").ifEmpty { (111..999).random().toString() }
        val formattedNumber = if (input.invoiceNumber.startsWith("Invoice #")) input.invoiceNumber else "Invoice #${input.invoiceNumber.removePrefix("#")}"
        val formattedAmount = "$${input.amount.toInt()}"

        val newItem = InvoiceListItem(
            invoiceId = newId,
            invoiceNumber = formattedNumber,
            clientId = input.clientId ?: "client_new_${newId}",
            clientName = clientName(input),
            formattedAmount = formattedAmount,
            status = InvoiceStatus.DUE_SOON,
            statusBadgeText = "Due Soon",
            dueDateEpochMillis = input.dueDateEpochMillis,
            updatedAtEpochMillis = System.currentTimeMillis()
        )

        invoices.update { current ->
            listOf(newItem) + current
        }

        return Result.success(formattedNumber)
    }

    private fun clientName(input: NewInvoiceInput): String {
        return input.clientName.ifBlank { "Client" }
    }

    override suspend fun updateInvoiceStatus(invoiceId: String, status: InvoiceStatus): Result<Unit> {
        invoices.update { current ->
            current.map { item ->
                if (item.invoiceId == invoiceId) {
                    item.copy(
                        status = status,
                        statusBadgeText = if (status == InvoiceStatus.PAID) "Paid" else "Unpaid",
                        updatedAtEpochMillis = System.currentTimeMillis()
                    )
                } else {
                    item
                }
            }
        }
        return Result.success(Unit)
    }
}
