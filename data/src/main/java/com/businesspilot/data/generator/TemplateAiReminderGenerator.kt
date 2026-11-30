package com.businesspilot.data.generator

import com.businesspilot.domain.model.GeneratedReminder
import com.businesspilot.domain.model.InvoiceDetail
import com.businesspilot.domain.model.ReminderTone
import com.businesspilot.domain.model.UserSettings

class TemplateAiReminderGenerator : AiReminderGenerator {

    override suspend fun generate(
        detail: InvoiceDetail,
        tone: ReminderTone,
        settings: UserSettings
    ): Result<GeneratedReminder> {
        val signature = if (settings.autoAttachSignature && settings.senderName.isNotBlank()) {
            "\n\nBest regards,\n${settings.senderName}\n${settings.businessName}"
        } else {
            ""
        }

        val reminder = when (tone) {
            ReminderTone.FRIENDLY -> GeneratedReminder(
                tone = tone,
                subject = "Quick check-in regarding ${detail.invoiceNumber}",
                body = "Hi ${detail.clientContactName},\n\nHope you're having a great week! Just following up on ${detail.invoiceNumber} for ${detail.formattedAmount} which was due on ${detail.dueDateFormatted}.\n\nCould you please confirm when payment will be processed? Thanks so much!$signature"
            )
            ReminderTone.PROFESSIONAL -> GeneratedReminder(
                tone = tone,
                subject = "Payment Reminder: ${detail.invoiceNumber} - ${detail.clientName}",
                body = "Dear ${detail.clientContactName},\n\nThis is a friendly reminder that ${detail.invoiceNumber} (${detail.formattedAmount}) was due on ${detail.dueDateFormatted} and is currently ${detail.daysOverdue} days overdue.\n\nPlease let us know when we can expect payment or if you need another copy of the invoice.$signature"
            )
            ReminderTone.FIRM -> GeneratedReminder(
                tone = tone,
                subject = "URGENT: Overdue ${detail.invoiceNumber} (${detail.formattedAmount})",
                body = "Dear ${detail.clientContactName},\n\nWe have not yet received payment for ${detail.invoiceNumber} (${detail.formattedAmount}), which is now ${detail.daysOverdue} days past due.\n\nPlease submit payment today to avoid any interruption to services or late fees.$signature"
            )
            ReminderTone.FINAL_REMINDER -> GeneratedReminder(
                tone = tone,
                subject = "FINAL NOTICE: Overdue Payment for ${detail.invoiceNumber}",
                body = "FINAL REMINDER\n\nDear ${detail.clientContactName},\n\n${detail.invoiceNumber} (${detail.formattedAmount}) is now ${detail.daysOverdue} days overdue. This is our final attempt to resolve this matter directly.\n\nPlease settle this balance immediately to prevent further collection actions.$signature"
            )
        }
        return Result.success(reminder)
    }
}
