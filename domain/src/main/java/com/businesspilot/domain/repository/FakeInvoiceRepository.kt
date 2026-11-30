package com.businesspilot.domain.repository

import com.businesspilot.domain.model.InvoiceListItem
import com.businesspilot.domain.model.InvoiceStatus
import com.businesspilot.domain.model.NewInvoiceInput
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class FakeInvoiceRepository : InvoiceRepository {

    private val invoices = MutableStateFlow(
        listOf(
            InvoiceListItem(
                invoiceId = "104",
                invoiceNumber = "Invoice #104",
                clientId = "client_abc",
                clientName = "ABC Studio",
                formattedAmount = "$1,200",
                status = InvoiceStatus.OVERDUE,
                statusBadgeText = "12d Overdue"
            ),
            InvoiceListItem(
                invoiceId = "108",
                invoiceNumber = "Invoice #108",
                clientId = "client_pixel",
                clientName = "Pixel Labs",
                formattedAmount = "$800",
                status = InvoiceStatus.DUE_SOON,
                statusBadgeText = "Due Tomorrow"
            ),
            InvoiceListItem(
                invoiceId = "109",
                invoiceNumber = "Invoice #109",
                clientId = "client_nova",
                clientName = "Nova Media",
                formattedAmount = "$500",
                status = InvoiceStatus.OVERDUE,
                statusBadgeText = "5d Overdue"
            ),
            InvoiceListItem(
                invoiceId = "102",
                invoiceNumber = "Invoice #102",
                clientId = "client_abc",
                clientName = "ABC Studio",
                formattedAmount = "$2,400",
                status = InvoiceStatus.PAID,
                statusBadgeText = "Paid"
            ),
            InvoiceListItem(
                invoiceId = "110",
                invoiceNumber = "Invoice #110",
                clientId = "client_craft",
                clientName = "Craft Co",
                formattedAmount = "$1,650",
                status = InvoiceStatus.UNPAID,
                statusBadgeText = "Unpaid"
            )
        )
    )

    override fun observeInvoices(): Flow<List<InvoiceListItem>> {
        return invoices.asStateFlow()
    }

    override suspend fun addInvoice(input: NewInvoiceInput): Result<String> {
        val newId = input.invoiceNumber.replace("[^0-9]".toRegex(), "").ifEmpty { (111..999).random().toString() }
        val formattedNumber = if (input.invoiceNumber.startsWith("Invoice #")) input.invoiceNumber else "Invoice #${input.invoiceNumber.removePrefix("#")}"
        val formattedAmount = "$${input.amount.toInt()}"

        val newItem = InvoiceListItem(
            invoiceId = newId,
            invoiceNumber = formattedNumber,
            clientId = input.clientId ?: "client_new_${newId}",
            clientName = input.clientName,
            formattedAmount = formattedAmount,
            status = InvoiceStatus.DUE_SOON,
            statusBadgeText = "Due Soon"
        )

        invoices.update { current ->
            listOf(newItem) + current
        }

        return Result.success(formattedNumber)
    }
}
