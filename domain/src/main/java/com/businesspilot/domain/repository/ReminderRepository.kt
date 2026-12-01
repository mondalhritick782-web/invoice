package com.businesspilot.domain.repository

import com.businesspilot.domain.model.CommunicationEvent
import com.businesspilot.domain.model.GeneratedReminder
import com.businesspilot.domain.model.InvoiceDetail
import com.businesspilot.domain.model.ReminderTone
import kotlinx.coroutines.flow.Flow

interface ReminderRepository {
    fun observeInvoiceDetail(invoiceId: String): Flow<InvoiceDetail>
    fun observeCommunicationHistory(invoiceId: String): Flow<List<CommunicationEvent>>
    suspend fun generateReminder(invoiceId: String, tone: ReminderTone): Result<GeneratedReminder>
    suspend fun markReminderAsSent(invoiceId: String, tone: ReminderTone, finalMessage: String): Result<Unit>
    suspend fun updateInvoiceStatus(invoiceId: String, isPaid: Boolean): Result<Unit>
}
