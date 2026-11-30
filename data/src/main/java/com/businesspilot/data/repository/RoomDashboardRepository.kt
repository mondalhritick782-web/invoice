package com.businesspilot.data.repository

import com.businesspilot.data.db.dao.InvoiceDao
import com.businesspilot.data.util.InvoiceStatusCalculator
import com.businesspilot.domain.model.DashboardSummary
import com.businesspilot.domain.model.InvoiceStatus
import com.businesspilot.domain.model.PaymentActivity
import com.businesspilot.domain.repository.DashboardRepository
import com.businesspilot.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class RoomDashboardRepository(
    private val invoiceDao: InvoiceDao,
    private val settingsRepository: SettingsRepository
) : DashboardRepository {

    override fun getDashboardSummary(): Flow<DashboardSummary> {
        return combine(
            invoiceDao.observeAllInvoices(),
            settingsRepository.observeSettings()
        ) { rawInvoices, settings ->
            val symbol = InvoiceStatusCalculator.parseCurrencySymbol(settings.defaultCurrencySymbol)

            var outstandingTotal = 0.0
            var overdueTotal = 0.0
            var dueSoonTotal = 0.0
            var paidTotal = 0.0

            var oldestOverdueMillis: Long? = null
            var oldestOverdueInvoiceId: String? = null

            var overdueCount = 0
            var dueSoonCount = 0

            val activities = mutableListOf<PaymentActivity>()

            rawInvoices.forEach { item ->
                val (status, badgeText) = InvoiceStatusCalculator.computeInvoiceStatus(
                    dueDateEpochMillis = item.invoice.dueDateEpochMillis,
                    isPaid = item.invoice.isPaid
                )

                val amount = item.invoice.amount

                if (item.invoice.isPaid) {
                    paidTotal += amount
                } else {
                    outstandingTotal += amount
                    when (status) {
                        InvoiceStatus.OVERDUE -> {
                            overdueTotal += amount
                            overdueCount++
                            if (oldestOverdueMillis == null || item.invoice.dueDateEpochMillis < oldestOverdueMillis!!) {
                                oldestOverdueMillis = item.invoice.dueDateEpochMillis
                                oldestOverdueInvoiceId = item.invoice.invoiceId
                            }
                        }
                        InvoiceStatus.DUE_SOON -> {
                            dueSoonTotal += amount
                            dueSoonCount++
                        }
                        else -> {}
                    }
                }

                activities.add(
                    PaymentActivity(
                        id = item.invoice.invoiceId,
                        invoiceNumber = item.invoice.invoiceNumber,
                        statusSubtitle = badgeText,
                        status = status,
                        amountFormatted = "$symbol${amount.toInt()}"
                    )
                )
            }

            val aiRecommendation = when {
                overdueCount > 0 -> "$overdueCount invoice${if (overdueCount > 1) "s" else ""} need attention. Start with your oldest overdue invoice."
                dueSoonCount > 0 -> "$dueSoonCount invoice${if (dueSoonCount > 1) "s" else ""} due soon. Review reminders to prompt early payment."
                else -> "All payments are up to date! Great job managing your cash flow."
            }

            DashboardSummary(
                outstandingAmount = "$symbol${outstandingTotal.toInt()}",
                overdueAmount = "$symbol${overdueTotal.toInt()}",
                dueSoonAmount = "$symbol${dueSoonTotal.toInt()}",
                paidAmount = "$symbol${paidTotal.toInt()}",
                activities = activities,
                aiRecommendation = aiRecommendation,
                oldestOverdueInvoiceId = oldestOverdueInvoiceId ?: activities.firstOrNull { it.status == InvoiceStatus.OVERDUE }?.id
            )
        }
    }
}
