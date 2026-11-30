package com.businesspilot.domain.repository

import com.businesspilot.domain.model.InvoiceListItem
import com.businesspilot.domain.model.NewInvoiceInput
import kotlinx.coroutines.flow.Flow

interface InvoiceRepository {
    fun observeInvoices(): Flow<List<InvoiceListItem>>
    suspend fun addInvoice(input: NewInvoiceInput): Result<String>
}
