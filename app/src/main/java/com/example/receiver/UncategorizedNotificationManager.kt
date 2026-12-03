package com.example.receiver

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.data.ExpenseTransaction

object UncategorizedNotificationManager {

    const val CHANNEL_ID = "uncategorized_payments_channel"
    const val EXTRA_TRANSACTION_ID = "extra_transaction_id"

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "Uncategorized Payments"
            val descriptionText = "Notifications asking for categories for unrecognized UPI/Card payments"
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(CHANNEL_ID, name, importance).apply {
                description = descriptionText
            }
            val notificationManager: NotificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    fun showUncategorizedNotification(context: Context, transaction: ExpenseTransaction) {
        createNotificationChannel(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_TRANSACTION_ID, transaction.id)
        }

        val pendingIntent: PendingIntent = PendingIntent.getActivity(
            context,
            transaction.id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Categorise Payment: ₹${transaction.amount}")
            .setContentText("What category is ${transaction.merchantName}? Tap to set and save rule.")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("We detected a payment of ₹${transaction.amount} at '${transaction.merchantName}' via ${transaction.paymentMethod}. Tap to select a category so future transactions are auto-categorised!")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        try {
            with(NotificationManagerCompat.from(context)) {
                notify(transaction.id.toInt(), builder.build())
            }
        } catch (e: SecurityException) {
            // Permission POST_NOTIFICATIONS missing or denied
            e.printStackTrace()
        }
    }
}
