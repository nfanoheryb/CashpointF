package com.example.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.example.data.local.CashPointDatabase
import com.example.data.repository.CashPointRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class MvolaSmsReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        val smsMessages = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        if (smsMessages.isEmpty()) return

        // Group multipart PDUs by sender so long MVola messages are reconstructed cleanly
        val grouped = linkedMapOf<String, Pair<StringBuilder, Long>>()
        for (sms in smsMessages) {
            val sender = sms.displayOriginatingAddress ?: sms.originatingAddress ?: "unknown"
            val body = sms.displayMessageBody ?: sms.messageBody ?: ""
            val timestamp = sms.timestampMillis.takeIf { it > 0L } ?: System.currentTimeMillis()
            val entry = grouped.getOrPut(sender) { StringBuilder() to timestamp }
            entry.first.append(body)
        }

        val messages = grouped.values.map { (sb, ts) -> sb.toString() to ts }
        val pendingResult = goAsync()
        val appContext = context.applicationContext

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val dao = CashPointDatabase.getInstance(appContext).mvolaDao()
                val repository = CashPointRepository(dao)
                repository.ingestSmsMessages(messages)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
