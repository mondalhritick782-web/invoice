package com.businesspilot.data.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class OverdueInvoiceWorker(
    private val appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    companion object {
        const val CHANNEL_ID = "overdue_invoices_channel"
        const val NOTIFICATION_ID = 1001
    }

    override suspend fun doWork(): Result {
        return try {
            val appClass = Class.forName("com.businesspilot.myapplication.InvoiceChaserApplication")
            val containerProp = appClass.getMethod("getContainer").invoke(appContext.applicationContext)
            val dbProp = containerProp?.javaClass?.getMethod("getDatabase")?.invoke(containerProp) as? com.businesspilot.data.db.AppDatabase
                ?: return Result.failure()

            val invoices = dbProp.invoiceDao().getAllInvoices()
            val now = System.currentTimeMillis()
            val overdueInvoices = invoices.filter { !it.isPaid && it.dueDateEpochMillis < now }

            if (overdueInvoices.isNotEmpty()) {
                val count = overdueInvoices.size
                val totalAmount = overdueInvoices.sumOf { it.amount }
                val formattedAmount = "$${totalAmount.toInt()}"

                showNotification(count, formattedAmount)
            }

            Result.success()
        } catch (_: Exception) {
            Result.failure()
        }
    }

    private fun showNotification(count: Int, formattedAmount: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ActivityCompat.checkSelfPermission(
                    appContext,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                return
            }
        }

        val notificationManager =
            appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Overdue Invoice Reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Daily reminders for overdue client invoices"
            }
            notificationManager.createNotificationChannel(channel)
        }

        val launchIntent = appContext.packageManager.getLaunchIntentForPackage(appContext.packageName)
            ?: Intent().apply {
                setClassName(appContext.packageName, "com.businesspilot.myapplication.MainActivity")
            }
        launchIntent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP

        val pendingIntent = PendingIntent.getActivity(
            appContext,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = "$count overdue invoice${if (count > 1) "s" else ""} need attention"
        val text = "$formattedAmount pending. Tap to send a quick reminder."

        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(appContext).notify(NOTIFICATION_ID, notification)
    }
}
