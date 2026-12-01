package com.businesspilot.data.util

import com.businesspilot.domain.model.InvoiceStatus
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

object InvoiceStatusCalculator {

    fun parseCurrencySymbol(rawCurrency: String): String {
        val upper = rawCurrency.trim().uppercase()
        return when {
            upper.contains("INR") || upper.contains("₹") -> "₹"
            upper.contains("GBP") || upper.contains("£") -> "£"
            upper.contains("EUR") || upper.contains("€") -> "€"
            upper.contains("USD") || upper.contains("$") -> "$"
            else -> "$"
        }
    }

    fun getStartOfTodayMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        val localZone = ZoneId.systemDefault()
        return Instant.ofEpochMilli(nowMillis)
            .atZone(localZone)
            .toLocalDate()
            .atStartOfDay(localZone)
            .toInstant()
            .toEpochMilli()
    }

    fun getDaysUntilDue(dueDateEpochMillis: Long, nowMillis: Long = System.currentTimeMillis()): Long {
        val localZone = ZoneId.systemDefault()
        val todayLocalDate = Instant.ofEpochMilli(nowMillis).atZone(localZone).toLocalDate()
        val dueLocalDate = Instant.ofEpochMilli(dueDateEpochMillis).atZone(localZone).toLocalDate()
        return ChronoUnit.DAYS.between(todayLocalDate, dueLocalDate)
    }

    fun computeInvoiceStatus(
        dueDateEpochMillis: Long,
        isPaid: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): Pair<InvoiceStatus, String> {
        if (isPaid) {
            return Pair(InvoiceStatus.PAID, "Paid")
        }

        val startOfToday = getStartOfTodayMillis(nowMillis)
        if (dueDateEpochMillis < startOfToday) {
            val daysUntil = getDaysUntilDue(dueDateEpochMillis, nowMillis)
            val daysOverdue = if (daysUntil < 0) -daysUntil else 1L
            return Pair(InvoiceStatus.OVERDUE, "${daysOverdue}d Overdue")
        } else {
            val daysUntil = getDaysUntilDue(dueDateEpochMillis, nowMillis)
            val badgeText = when {
                daysUntil <= 0L -> "Due Today"
                daysUntil == 1L -> "Due Tomorrow"
                daysUntil in 2L..7L -> "Due in ${daysUntil}d"
                else -> {
                    val localZone = ZoneId.systemDefault()
                    val dueLocalDate = Instant.ofEpochMilli(dueDateEpochMillis)
                        .atZone(localZone)
                        .toLocalDate()
                    val formatter = DateTimeFormatter.ofPattern("d MMM", Locale.US)
                    "Due ${formatter.format(dueLocalDate)}"
                }
            }
            return Pair(InvoiceStatus.DUE_SOON, badgeText)
        }
    }
}
