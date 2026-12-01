package com.businesspilot.domain.repository

import com.businesspilot.domain.model.InvoiceListItem
import com.businesspilot.domain.model.InvoiceStatus
import com.businesspilot.domain.model.NewInvoiceInput
import kotlinx.coroutines.flow.Flow

interface InvoiceRepository {
    fun observeInvoices(): Flow<List<InvoiceListItem>>
    suspend fun getNextInvoiceNumber(): String
    suspend fun isInvoiceNumberUsed(invoiceNumber: String, excludeInvoiceId: String? = null): Boolean
    suspend fun addInvoice(input: NewInvoiceInput): Result<String>
    suspend fun updateInvoiceStatus(invoiceId: String, status: InvoiceStatus): Result<Unit>
}
