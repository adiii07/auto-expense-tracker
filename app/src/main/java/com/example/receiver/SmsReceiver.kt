package com.example.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.example.data.AppDatabase
import com.example.data.ExpenseRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SmsReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Telephony.Sms.Intents.SMS_RECEIVED_ACTION) {
            val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
            if (messages.isNullOrEmpty()) return

            val sender = messages.firstOrNull()?.originatingAddress
            val timestamp = messages.firstOrNull()?.timestampMillis ?: System.currentTimeMillis()
            val fullSmsBody = messages.joinToString("") { it.messageBody ?: "" }
            if (fullSmsBody.isBlank()) return

            val pendingResult = goAsync()

            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val db = AppDatabase.getDatabase(context)
                    val repo = ExpenseRepository(db.transactionDao(), db.categoryDao(), db.merchantMappingDao())
                    repo.processAndStoreSms(
                        smsBody = fullSmsBody,
                        context = context,
                        timestamp = timestamp,
                        sender = sender
                    )
                } catch (e: Exception) {
                    e.printStackTrace()
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
