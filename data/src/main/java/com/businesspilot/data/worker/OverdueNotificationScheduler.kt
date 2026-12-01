package com.businesspilot.data.worker

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

object OverdueNotificationScheduler {

    private const val WORK_NAME = "overdue_invoices_daily_work"

    fun scheduleDailyCheck(context: Context) {
        val dailyWorkRequest = PeriodicWorkRequestBuilder<OverdueInvoiceWorker>(24, TimeUnit.HOURS)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            dailyWorkRequest
        )
    }

    fun cancelDailyCheck(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }

    fun triggerImmediateTest(context: Context) {
        val oneTimeRequest = OneTimeWorkRequestBuilder<OverdueInvoiceWorker>()
            .build()

        WorkManager.getInstance(context).enqueue(oneTimeRequest)
    }
}
