package com.businesspilot.domain.repository

import com.businesspilot.domain.model.GeneratedReminder
import com.businesspilot.domain.model.InvoiceDetail
import com.businesspilot.domain.model.InvoiceStatus
import com.businesspilot.domain.model.ReminderTone
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeReminderRepository : ReminderRepository {

    private val invoiceDetailsMap = MutableStateFlow(
        mapOf(
            "104" to InvoiceDetail(
                invoiceId = "104",
                invoiceNumber = "INVOICE #104",
                clientId = "client_abc",
                clientName = "ABC Studio",
                clientContactName = "Alex Morgan",
                clientEmail = "alex@abcstudio.com",
                formattedAmount = "$1,200",
                dueDateFormatted = "15 November",
                daysOverdue = 13,
                status = InvoiceStatus.OVERDUE
            ),
            "108" to InvoiceDetail(
                invoiceId = "108",
                invoiceNumber = "INVOICE #108",
                clientId = "client_xyz",
                clientName = "XYZ Media",
                clientContactName = "Sam Wilson",
                clientEmail = "sam@xyzmedia.com",
                formattedAmount = "$1,250",
                dueDateFormatted = "Tomorrow",
                daysOverdue = 0,
                status = InvoiceStatus.DUE_SOON
            )
        )
    )

    private val sentReminders = mutableListOf<String>()

    override fun observeInvoiceDetail(invoiceId: String): Flow<InvoiceDetail> {
        return invoiceDetailsMap.map { map ->
            map[invoiceId] ?: InvoiceDetail(
                invoiceId = invoiceId,
                invoiceNumber = "INVOICE #$invoiceId",
                clientId = "client_default",
                clientName = "ABC Studio",
                clientContactName = "Alex Morgan",
                clientEmail = "alex@abcstudio.com",
                formattedAmount = "$1,200",
                dueDateFormatted = "15 November",
                daysOverdue = 13,
                status = InvoiceStatus.OVERDUE
            )
        }
    }

    override suspend fun generateReminder(invoiceId: String, tone: ReminderTone): Result<GeneratedReminder> {
        val detail = invoiceDetailsMap.value[invoiceId] ?: InvoiceDetail(
            invoiceId = invoiceId,
            invoiceNumber = "INVOICE #$invoiceId",
            clientId = "client_default",
            clientName = "ABC Studio",
            clientContactName = "Alex Morgan",
            clientEmail = "alex@abcstudio.com",
            formattedAmount = "$1,200",
            dueDateFormatted = "15 November",
            daysOverdue = 13,
            status = InvoiceStatus.OVERDUE
        )

        val reminder = when (tone) {
            ReminderTone.FRIENDLY -> GeneratedReminder(
                tone = tone,
                subject = "Quick check-in regarding ${detail.invoiceNumber}",
                body = "Hi ${detail.clientContactName},\n\nHope you're having a great week! Just following up on ${detail.invoiceNumber} for ${detail.formattedAmount} which was due on ${detail.dueDateFormatted}.\n\nCould you please confirm when payment will be processed? Thanks so much!\n\nBest regards,\nYour Accounts Team"
            )
            ReminderTone.PROFESSIONAL -> GeneratedReminder(
                tone = tone,
                subject = "Payment Reminder: ${detail.invoiceNumber} - ${detail.clientName}",
                body = "Dear ${detail.clientContactName},\n\nThis is a friendly reminder that ${detail.invoiceNumber} (${detail.formattedAmount}) was due on ${detail.dueDateFormatted} and is currently ${detail.daysOverdue} days overdue.\n\nPlease let us know when we can expect payment or if you need another copy of the invoice.\n\nBest regards,\nYour Finance Team"
            )
            ReminderTone.FIRM -> GeneratedReminder(
                tone = tone,
                subject = "URGENT: Overdue ${detail.invoiceNumber} (${detail.formattedAmount})",
                body = "Dear ${detail.clientContactName},\n\nWe have not yet received payment for ${detail.invoiceNumber} (${detail.formattedAmount}), which is now ${detail.daysOverdue} days past due.\n\nPlease submit payment today to avoid any interruption to services or late fees.\n\nSincerely,\nAccounts Receivable"
            )
            ReminderTone.FINAL_REMINDER -> GeneratedReminder(
                tone = tone,
                subject = "FINAL NOTICE: Overdue Payment for ${detail.invoiceNumber}",
                body = "FINAL REMINDER\n\nDear ${detail.clientContactName},\n\n${detail.invoiceNumber} (${detail.formattedAmount}) is now ${detail.daysOverdue} days overdue. This is our final attempt to resolve this matter directly.\n\nPlease settle this balance immediately to prevent further collection actions.\n\nRegards,\nFinance Management"
            )
        }
        return Result.success(reminder)
    }

    override suspend fun markReminderAsSent(invoiceId: String, tone: ReminderTone, finalMessage: String): Result<Unit> {
        sentReminders.add("$invoiceId-$tone")
        return Result.success(Unit)
    }
}
