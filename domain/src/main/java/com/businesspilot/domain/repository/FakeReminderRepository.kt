package com.businesspilot.domain.repository

import com.businesspilot.domain.model.GeneratedReminder
import com.businesspilot.domain.model.InvoiceDetail
import com.businesspilot.domain.model.InvoiceStatus
import com.businesspilot.domain.model.ReminderTone
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map

class FakeReminderRepository(
    private val userProfileRepository: UserProfileRepository? = null,
    private val settingsRepository: SettingsRepository? = null
) : ReminderRepository {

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
        val detail = observeInvoiceDetail(invoiceId).firstOrNull() ?: InvoiceDetail(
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

        val profile = userProfileRepository?.observeProfile()?.firstOrNull()
        val paymentDetails = profile?.paymentDetails?.trim().orEmpty()
        val paymentBlock = if (paymentDetails.isNotBlank()) "\n\nPayment Details:\n$paymentDetails" else ""
        val sender = profile?.fullName?.ifBlank { "John Smith" } ?: "John Smith"
        val business = profile?.businessName?.ifBlank { "ABC Studio" } ?: "ABC Studio"
        val signature = "$paymentBlock\n\nBest regards,\n$sender\n$business"

        val baseMessage = when (tone) {
            ReminderTone.FRIENDLY -> "Hi ${detail.clientContactName},\n\nHope you're having a great week! Just following up on ${detail.invoiceNumber} for ${detail.formattedAmount} which was due on ${detail.dueDateFormatted}.\n\nCould you please confirm when payment will be processed? Thanks so much!"
            ReminderTone.PROFESSIONAL -> "Dear ${detail.clientContactName},\n\nThis is a friendly reminder that ${detail.invoiceNumber} (${detail.formattedAmount}) was due on ${detail.dueDateFormatted} and is currently ${detail.daysOverdue} days overdue.\n\nPlease let us know when we can expect payment or if you need another copy of the invoice."
            ReminderTone.FIRM -> "Dear ${detail.clientContactName},\n\nWe have not yet received payment for ${detail.invoiceNumber} (${detail.formattedAmount}), which is now ${detail.daysOverdue} days past due.\n\nPlease submit payment today to avoid any interruption to services or late fees."
            ReminderTone.FINAL_REMINDER -> "FINAL REMINDER\n\nDear ${detail.clientContactName},\n\n${detail.invoiceNumber} (${detail.formattedAmount}) is now ${detail.daysOverdue} days overdue. This is our final attempt to resolve this matter directly.\n\nPlease settle this balance immediately to prevent further collection actions."
            ReminderTone.NEW_INVOICE_CREATED -> "Hi ${detail.clientContactName},\n\nA new invoice ${detail.invoiceNumber} for ${detail.formattedAmount} has been created, due on ${detail.dueDateFormatted}.\n\nThank you for your business!"
        }

        val message = "$baseMessage$signature"

        val reminder = GeneratedReminder(
            tone = tone,
            message = message,
            isEdited = false
        )
        return Result.success(reminder)
    }

    override suspend fun markReminderAsSent(invoiceId: String, tone: ReminderTone, finalMessage: String): Result<Unit> {
        sentReminders.add("$invoiceId-$tone")
        return Result.success(Unit)
    }

    override fun observeCommunicationHistory(invoiceId: String): Flow<List<com.businesspilot.domain.model.CommunicationEvent>> {
        return kotlinx.coroutines.flow.flowOf(
            listOf(
                com.businesspilot.domain.model.CommunicationEvent("1", "First reminder sent", "Nov 10"),
                com.businesspilot.domain.model.CommunicationEvent("2", "Second follow-up sent", "Nov 15")
            )
        )
    }

    override suspend fun updateInvoiceStatus(invoiceId: String, isPaid: Boolean): Result<Unit> {
        invoiceDetailsMap.value[invoiceId]?.let { current ->
            val updated = current.copy(status = if (isPaid) InvoiceStatus.PAID else InvoiceStatus.UNPAID)
            invoiceDetailsMap.value = invoiceDetailsMap.value + (invoiceId to updated)
        }
        return Result.success(Unit)
    }
}
