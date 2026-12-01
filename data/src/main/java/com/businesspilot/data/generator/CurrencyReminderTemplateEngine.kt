package com.businesspilot.data.generator

import com.businesspilot.domain.model.GeneratedReminder
import com.businesspilot.domain.model.InvoiceDetail
import com.businesspilot.domain.model.InvoiceStatus
import com.businesspilot.domain.model.ReminderTone
import com.businesspilot.domain.model.UserProfile
import com.businesspilot.domain.model.UserSettings
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

class CurrencyReminderTemplateEngine {

    fun generate(
        detail: InvoiceDetail,
        tone: ReminderTone,
        settings: UserSettings,
        userProfile: UserProfile? = null
    ): Result<GeneratedReminder> {
        val sender = userProfile?.fullName?.ifBlank { settings.senderName } ?: settings.senderName
        val business = userProfile?.businessName?.ifBlank { settings.businessName } ?: settings.businessName
        val paymentDetails = userProfile?.paymentDetails?.trim().orEmpty()

        val currencyCode = normalizeCurrencyCode(detail.currency)
        val formattedAmount = formatAmount(detail.amount, currencyCode)

        val isOverdue = detail.status == InvoiceStatus.OVERDUE && detail.daysOverdue > 0

        val paymentBlock = if (paymentDetails.isNotBlank()) {
            "\n\nPayment Details:\n$paymentDetails"
        } else ""

        val signature = if (settings.autoAttachSignature && sender.isNotBlank()) {
            "$paymentBlock\n\nBest regards,\n$sender${if (business.isNotBlank()) "\n$business" else ""}"
        } else if (paymentBlock.isNotBlank()) {
            paymentBlock
        } else {
            ""
        }

        val contactName = detail.clientContactName.ifBlank { detail.clientName }
        val companyName = detail.clientName

        val (_, bodyTemplate) = getTemplate(currencyCode, tone, isOverdue)

        val rawBody = substituteVariables(
            bodyTemplate,
            clientName = contactName,
            clientCompany = companyName,
            invoiceNumber = detail.invoiceNumber,
            amount = formattedAmount,
            dueDate = detail.dueDateFormatted,
            daysOverdue = detail.daysOverdue.toString(),
            senderName = sender,
            businessName = business
        )

        val finalMessage = "$rawBody$signature"

        return Result.success(
            GeneratedReminder(
                tone = tone,
                message = finalMessage,
                isEdited = false
            )
        )
    }

    private fun normalizeCurrencyCode(raw: String): String {
        val upper = raw.uppercase(Locale.US)
        return when {
            upper.contains("INR") || upper.contains("₹") -> "INR"
            upper.contains("GBP") || upper.contains("£") -> "GBP"
            upper.contains("EUR") || upper.contains("€") -> "EUR"
            upper.contains("USD") || upper.contains("$") -> "USD"
            upper.length == 3 -> upper
            else -> "USD"
        }
    }

    private fun formatAmount(amountValue: Double, currencyCode: String): String {
        return try {
            val currency = Currency.getInstance(currencyCode)
            val format = NumberFormat.getCurrencyInstance(Locale.US).apply {
                this.currency = currency
                maximumFractionDigits = 2
            }
            format.format(amountValue)
        } catch (_: Exception) {
            val symbol = when (currencyCode) {
                "INR" -> "₹"
                "GBP" -> "£"
                "EUR" -> "€"
                else -> "$"
            }
            "$symbol${amountValue.toInt()}"
        }
    }

    private fun getTemplate(currencyCode: String, tone: ReminderTone, isOverdue: Boolean): Pair<String, String> {
        return when (currencyCode) {
            "INR" -> getInrTemplate(tone, isOverdue)
            "USD" -> getUsdTemplate(tone, isOverdue)
            "GBP" -> getGbpTemplate(tone, isOverdue)
            "EUR" -> getEurTemplate(tone, isOverdue)
            else -> getFallbackTemplate(tone, isOverdue)
        }
    }

    private fun getInrTemplate(tone: ReminderTone, isOverdue: Boolean): Pair<String, String> {
        if (!isOverdue) {
            return when (tone) {
                ReminderTone.FRIENDLY -> Pair(
                    "Friendly reminder for {invoiceNumber}",
                    "Hi {clientName},\n\nHope you are well! Just a quick reminder that invoice {invoiceNumber} for {amount} is due on {dueDate}.\n\nPlease let us know if you have any questions."
                )
                ReminderTone.PROFESSIONAL -> Pair(
                    "Upcoming Payment Reminder: {invoiceNumber}",
                    "Dear {clientName},\n\nThis is a friendly reminder that invoice {invoiceNumber} ({amount}) is due on {dueDate}.\n\nPlease process payment at your earliest convenience."
                )
                ReminderTone.FIRM -> Pair(
                    "Payment Reminder: Invoice {invoiceNumber} ({amount})",
                    "Dear {clientName},\n\nThis is a reminder that payment for invoice {invoiceNumber} ({amount}) is due on {dueDate}.\n\nPlease arrange for payment on or before the due date."
                )
                ReminderTone.FINAL_REMINDER -> Pair(
                    "Payment Due Reminder: {invoiceNumber}",
                    "Dear {clientName},\n\nThis is a reminder that invoice {invoiceNumber} ({amount}) is due on {dueDate}.\n\nPlease settle this balance by the due date."
                )
                ReminderTone.NEW_INVOICE_CREATED -> Pair(
                    "New Invoice {invoiceNumber} from {businessName}",
                    "Hi {clientName},\n\nA new invoice {invoiceNumber} for {amount} has been created, due on {dueDate}.\n\nPlease let us know if you have any questions."
                )
            }
        }
        return when (tone) {
            ReminderTone.FRIENDLY -> Pair(
                "Friendly follow-up regarding {invoiceNumber}",
                "Hi {clientName},\n\nHope you are well! Just checking in regarding invoice {invoiceNumber} for {amount} which was due on {dueDate}.\n\nPlease let us know when we can expect payment."
            )
            ReminderTone.PROFESSIONAL -> Pair(
                "Payment Reminder: {invoiceNumber} - {clientCompany}",
                "Dear {clientName},\n\nThis is a professional reminder that invoice {invoiceNumber} ({amount}) was due on {dueDate} and is currently {daysOverdue} days overdue.\n\nPlease process payment at your earliest convenience."
            )
            ReminderTone.FIRM -> Pair(
                "URGENT: Overdue Invoice {invoiceNumber} ({amount})",
                "Dear {clientName},\n\nWe have not yet received payment for invoice {invoiceNumber} ({amount}), which is now {daysOverdue} days past due.\n\nPlease arrange for immediate settlement."
            )
            ReminderTone.FINAL_REMINDER -> Pair(
                "FINAL NOTICE: Overdue Payment for {invoiceNumber}",
                "FINAL NOTICE\n\nDear {clientName},\n\nInvoice {invoiceNumber} ({amount}) is now {daysOverdue} days overdue. This is our final notice prior to further escalation.\n\nPlease settle this balance immediately."
            )
            ReminderTone.NEW_INVOICE_CREATED -> Pair(
                "New Invoice {invoiceNumber} from {businessName}",
                "Hi {clientName},\n\nA new invoice {invoiceNumber} for {amount} has been created, due on {dueDate}.\n\nPlease let us know if you have any questions."
            )
        }
    }

    private fun getUsdTemplate(tone: ReminderTone, isOverdue: Boolean): Pair<String, String> {
        if (!isOverdue) {
            return when (tone) {
                ReminderTone.FRIENDLY -> Pair(
                    "Quick check-in on {invoiceNumber}",
                    "Hi {clientName},\n\nHope you're having a great week! Just a quick reminder that {invoiceNumber} for {amount} is due on {dueDate}.\n\nPlease confirm when payment will be processed."
                )
                ReminderTone.PROFESSIONAL -> Pair(
                    "Upcoming Invoice Payment Reminder: {invoiceNumber}",
                    "Dear {clientName},\n\nThis is a friendly reminder that invoice {invoiceNumber} ({amount}) is due on {dueDate}.\n\nPlease process payment at your earliest convenience."
                )
                ReminderTone.FIRM -> Pair(
                    "Payment Due Reminder: {invoiceNumber} ({amount})",
                    "Dear {clientName},\n\nPayment for invoice {invoiceNumber} ({amount}) is due on {dueDate}.\n\nPlease submit payment by the due date."
                )
                ReminderTone.FINAL_REMINDER -> Pair(
                    "Payment Due Notice for {invoiceNumber}",
                    "Dear {clientName},\n\nInvoice {invoiceNumber} ({amount}) is due on {dueDate}.\n\nPlease settle this balance by the due date."
                )
                ReminderTone.NEW_INVOICE_CREATED -> Pair(
                    "New Invoice {invoiceNumber} from {businessName}",
                    "Hi {clientName},\n\nA new invoice {invoiceNumber} for {amount} has been created, due on {dueDate}.\n\nPlease let us know if you have any questions."
                )
            }
        }
        return when (tone) {
            ReminderTone.FRIENDLY -> Pair(
                "Quick check-in on {invoiceNumber}",
                "Hi {clientName},\n\nHope you're having a great week! Just following up on {invoiceNumber} for {amount} due on {dueDate}.\n\nCould you please confirm when payment will be processed?"
            )
            ReminderTone.PROFESSIONAL -> Pair(
                "Invoice Payment Reminder: {invoiceNumber}",
                "Dear {clientName},\n\nThis is a friendly reminder that invoice {invoiceNumber} ({amount}) was due on {dueDate} and is currently {daysOverdue} days overdue.\n\nPlease let us know when we can expect payment."
            )
            ReminderTone.FIRM -> Pair(
                "URGENT: Past Due Invoice {invoiceNumber} ({amount})",
                "Dear {clientName},\n\nPayment for invoice {invoiceNumber} ({amount}) is now {daysOverdue} days overdue.\n\nPlease submit payment promptly to avoid service interruption."
            )
            ReminderTone.FINAL_REMINDER -> Pair(
                "FINAL NOTICE: Outstanding Balance for {invoiceNumber}",
                "FINAL NOTICE\n\nDear {clientName},\n\nInvoice {invoiceNumber} ({amount}) is now {daysOverdue} days overdue. This is our final attempt to resolve this directly.\n\nPlease settle this balance immediately."
            )
            ReminderTone.NEW_INVOICE_CREATED -> Pair(
                "New Invoice {invoiceNumber} from {businessName}",
                "Hi {clientName},\n\nA new invoice {invoiceNumber} for {amount} has been created, due on {dueDate}.\n\nPlease let us know if you have any questions."
            )
        }
    }

    private fun getGbpTemplate(tone: ReminderTone, isOverdue: Boolean): Pair<String, String> {
        if (!isOverdue) {
            return when (tone) {
                ReminderTone.FRIENDLY -> Pair(
                    "Friendly reminder regarding {invoiceNumber}",
                    "Hi {clientName},\n\nHope all is well. Just sending a quick reminder about {invoiceNumber} for {amount} which is due on {dueDate}."
                )
                ReminderTone.PROFESSIONAL -> Pair(
                    "Upcoming Payment Reminder: {invoiceNumber} - {clientCompany}",
                    "Dear {clientName},\n\nWriting to remind you that invoice {invoiceNumber} ({amount}) is due on {dueDate}.\n\nPlease arrange payment at your earliest convenience."
                )
                ReminderTone.FIRM -> Pair(
                    "Payment Reminder: Invoice {invoiceNumber} ({amount})",
                    "Dear {clientName},\n\nPlease note that invoice {invoiceNumber} ({amount}) is due on {dueDate}.\n\nPlease ensure payment is remitted by the due date."
                )
                ReminderTone.FINAL_REMINDER -> Pair(
                    "Payment Due Notice: Invoice {invoiceNumber}",
                    "Dear {clientName},\n\nInvoice {invoiceNumber} ({amount}) is due on {dueDate}.\n\nPlease settle this balance by the due date."
                )
                ReminderTone.NEW_INVOICE_CREATED -> Pair(
                    "New Invoice {invoiceNumber} from {businessName}",
                    "Hi {clientName},\n\nA new invoice {invoiceNumber} for {amount} has been created, due on {dueDate}.\n\nPlease let us know if you have any questions."
                )
            }
        }
        return when (tone) {
            ReminderTone.FRIENDLY -> Pair(
                "Friendly reminder regarding {invoiceNumber}",
                "Hi {clientName},\n\nHope all is well. Just sending a gentle reminder about {invoiceNumber} for {amount} which was due on {dueDate}."
            )
            ReminderTone.PROFESSIONAL -> Pair(
                "Payment Reminder: {invoiceNumber} - {clientCompany}",
                "Dear {clientName},\n\nWriting to remind you that invoice {invoiceNumber} ({amount}) was due on {dueDate} and is now {daysOverdue} days overdue.\n\nPlease arrange payment at your earliest convenience."
            )
            ReminderTone.FIRM -> Pair(
                "URGENT: Overdue Invoice {invoiceNumber} ({amount})",
                "Dear {clientName},\n\nWe note that invoice {invoiceNumber} ({amount}) remains unpaid and is {daysOverdue} days overdue.\n\nPlease ensure payment is remitted immediately."
            )
            ReminderTone.FINAL_REMINDER -> Pair(
                "FINAL NOTICE: Overdue Invoice {invoiceNumber}",
                "FINAL NOTICE\n\nDear {clientName},\n\nInvoice {invoiceNumber} ({amount}) is {daysOverdue} days past due. This is our final notice before taking further action.\n\nPlease settle immediately."
            )
            ReminderTone.NEW_INVOICE_CREATED -> Pair(
                "New Invoice {invoiceNumber} from {businessName}",
                "Hi {clientName},\n\nA new invoice {invoiceNumber} for {amount} has been created, due on {dueDate}.\n\nPlease let us know if you have any questions."
            )
        }
    }

    private fun getEurTemplate(tone: ReminderTone, isOverdue: Boolean): Pair<String, String> {
        if (!isOverdue) {
            return when (tone) {
                ReminderTone.FRIENDLY -> Pair(
                    "Friendly check-in: {invoiceNumber}",
                    "Hi {clientName},\n\nHope you are having a good week. Just a quick reminder regarding invoice {invoiceNumber} for {amount} due on {dueDate}.\n\nThank you!"
                )
                ReminderTone.PROFESSIONAL -> Pair(
                    "Upcoming Reminder: Invoice {invoiceNumber}",
                    "Dear {clientName},\n\nThis is a reminder that invoice {invoiceNumber} ({amount}) is due on {dueDate}.\n\nPlease process payment when possible."
                )
                ReminderTone.FIRM -> Pair(
                    "Payment Due Reminder: Invoice {invoiceNumber} ({amount})",
                    "Dear {clientName},\n\nInvoice {invoiceNumber} ({amount}) is due on {dueDate}.\n\nPlease remit payment on or before the due date."
                )
                ReminderTone.FINAL_REMINDER -> Pair(
                    "Payment Due Notice for {invoiceNumber}",
                    "Dear {clientName},\n\nInvoice {invoiceNumber} ({amount}) is due on {dueDate}.\n\nPlease settle the balance by the due date."
                )
                ReminderTone.NEW_INVOICE_CREATED -> Pair(
                    "New Invoice {invoiceNumber} from {businessName}",
                    "Hi {clientName},\n\nA new invoice {invoiceNumber} for {amount} has been created, due on {dueDate}.\n\nPlease let us know if you have any questions."
                )
            }
        }
        return when (tone) {
            ReminderTone.FRIENDLY -> Pair(
                "Friendly check-in: {invoiceNumber}",
                "Hi {clientName},\n\nHope you are having a good week. Just a quick reminder regarding invoice {invoiceNumber} for {amount} due on {dueDate}.\n\nThank you!"
            )
            ReminderTone.PROFESSIONAL -> Pair(
                "Reminder: Outstanding Invoice {invoiceNumber}",
                "Dear {clientName},\n\nThis is a reminder that invoice {invoiceNumber} ({amount}) was due on {dueDate} and is currently {daysOverdue} days overdue.\n\nPlease process payment when possible."
            )
            ReminderTone.FIRM -> Pair(
                "URGENT: Overdue Invoice {invoiceNumber} ({amount})",
                "Dear {clientName},\n\nInvoice {invoiceNumber} ({amount}) is now {daysOverdue} days overdue and remains unpaid.\n\nPlease remit payment promptly."
            )
            ReminderTone.FINAL_REMINDER -> Pair(
                "FINAL NOTICE: Outstanding Payment for {invoiceNumber}",
                "FINAL NOTICE\n\nDear {clientName},\n\nInvoice {invoiceNumber} ({amount}) is {daysOverdue} days overdue. This is our final notice before escalation.\n\nPlease settle the balance immediately."
            )
            ReminderTone.NEW_INVOICE_CREATED -> Pair(
                "New Invoice {invoiceNumber} from {businessName}",
                "Hi {clientName},\n\nA new invoice {invoiceNumber} for {amount} has been created, due on {dueDate}.\n\nPlease let us know if you have any questions."
            )
        }
    }

    private fun getFallbackTemplate(tone: ReminderTone, isOverdue: Boolean): Pair<String, String> {
        if (!isOverdue) {
            return when (tone) {
                ReminderTone.FRIENDLY -> Pair(
                    "Friendly reminder for {invoiceNumber}",
                    "Hi {clientName},\n\nJust a friendly follow-up regarding invoice {invoiceNumber} for {amount} due on {dueDate}."
                )
                ReminderTone.PROFESSIONAL -> Pair(
                    "Upcoming Payment Reminder: {invoiceNumber}",
                    "Dear {clientName},\n\nThis is a professional reminder regarding invoice {invoiceNumber} ({amount}), which is due on {dueDate}."
                )
                ReminderTone.FIRM -> Pair(
                    "Payment Due Reminder: Invoice {invoiceNumber}",
                    "Dear {clientName},\n\nInvoice {invoiceNumber} ({amount}) is due on {dueDate}. Please remit payment by the due date."
                )
                ReminderTone.FINAL_REMINDER -> Pair(
                    "Payment Due Notice: {invoiceNumber}",
                    "Dear {clientName},\n\nInvoice {invoiceNumber} ({amount}) is due on {dueDate}. Please settle balance by the due date."
                )
                ReminderTone.NEW_INVOICE_CREATED -> Pair(
                    "New Invoice {invoiceNumber}",
                    "Hi {clientName},\n\nA new invoice {invoiceNumber} for {amount} has been created, due on {dueDate}."
                )
            }
        }
        return when (tone) {
            ReminderTone.FRIENDLY -> Pair(
                "Friendly reminder for {invoiceNumber}",
                "Hi {clientName},\n\nJust a friendly follow-up regarding invoice {invoiceNumber} for {amount} due on {dueDate}."
            )
            ReminderTone.PROFESSIONAL -> Pair(
                "Payment Reminder: {invoiceNumber}",
                "Dear {clientName},\n\nThis is a professional reminder regarding invoice {invoiceNumber} ({amount}), which was due on {dueDate} ({daysOverdue} days overdue)."
            )
            ReminderTone.FIRM -> Pair(
                "URGENT: Overdue Invoice {invoiceNumber}",
                "Dear {clientName},\n\nInvoice {invoiceNumber} ({amount}) is now {daysOverdue} days overdue. Please remit payment immediately."
            )
            ReminderTone.FINAL_REMINDER -> Pair(
                "FINAL NOTICE: {invoiceNumber}",
                "FINAL NOTICE\n\nDear {clientName},\n\nInvoice {invoiceNumber} ({amount}) is {daysOverdue} days past due. Immediate settlement is required."
            )
            ReminderTone.NEW_INVOICE_CREATED -> Pair(
                "New Invoice {invoiceNumber}",
                "Hi {clientName},\n\nA new invoice {invoiceNumber} for {amount} has been created, due on {dueDate}."
            )
        }
    }

    private fun substituteVariables(
        template: String,
        clientName: String,
        clientCompany: String,
        invoiceNumber: String,
        amount: String,
        dueDate: String,
        daysOverdue: String,
        senderName: String,
        businessName: String
    ): String {
        return template
            .replace("{clientName}", clientName)
            .replace("{clientCompany}", clientCompany)
            .replace("{invoiceNumber}", invoiceNumber)
            .replace("{amount}", amount)
            .replace("{dueDate}", dueDate)
            .replace("{daysOverdue}", daysOverdue)
            .replace("{senderName}", senderName)
            .replace("{businessName}", businessName)
    }
}
