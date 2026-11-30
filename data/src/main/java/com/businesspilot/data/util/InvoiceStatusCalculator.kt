package com.businesspilot.data.util

import com.businesspilot.domain.model.InvoiceStatus
import java.util.concurrent.TimeUnit

object InvoiceStatusCalculator {

    fun parseCurrencySymbol(rawCurrency: String): String {
        return rawCurrency.trim().split(" ").firstOrNull() ?: "$"
    }

    fun computeInvoiceStatus(
        dueDateEpochMillis: Long,
        isPaid: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): Pair<InvoiceStatus, String> {
        if (isPaid) {
            return Pair(InvoiceStatus.PAID, "Paid")
        }

        val diffMillis = dueDateEpochMillis - nowMillis
        return if (diffMillis < 0) {
            val daysOverdue = TimeUnit.MILLISECONDS.toDays(-diffMillis).coerceAtLeast(1)
            Pair(InvoiceStatus.OVERDUE, "${daysOverdue}d Overdue")
        } else if (diffMillis <= TimeUnit.DAYS.toMillis(2)) {
            val daysUntil = TimeUnit.MILLISECONDS.toDays(diffMillis)
            val text = if (daysUntil <= 1) "Due Tomorrow" else "Due Soon"
            Pair(InvoiceStatus.DUE_SOON, text)
        } else {
            Pair(InvoiceStatus.UNPAID, "Unpaid")
        }
    }
}
