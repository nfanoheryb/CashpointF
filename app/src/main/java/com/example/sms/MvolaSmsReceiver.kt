package com.example.sms

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Telephony
import androidx.core.content.ContextCompat
import com.example.data.local.CashPointDatabase
import com.example.data.repository.CashPointRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MvolaSmsReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        val smsMessages = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        if (smsMessages.isEmpty()) return

        // Group multipart PDUs by sender + timestamp window so consecutive SMS aren't glued into one line
        val trailingRefRegex = Regex(
            """(?:(?:Ref|ID|Trans(?:action)?\s*Id|Txn\s*Id|TID)\s*[:.]?\s*[A-Za-z0-9._-]+|Orange\s+Money\s+vous\s+remercie|Airtel\s+Money\s+vous\s+remercie)\.?\s*$""",
            RegexOption.IGNORE_CASE
        )
        val grouped = linkedMapOf<String, Pair<StringBuilder, Long>>()
        for (sms in smsMessages) {
            val sender = sms.displayOriginatingAddress ?: sms.originatingAddress ?: "unknown"
            val body = sms.displayMessageBody ?: sms.messageBody ?: ""
            val timestamp = sms.timestampMillis.takeIf { it > 0L } ?: System.currentTimeMillis()
            val key = "$sender@${timestamp / 2_000L}"
            val entry = grouped.getOrPut(key) { StringBuilder() to timestamp }
            if (entry.first.isNotEmpty() && trailingRefRegex.containsMatchIn(entry.first)) {
                entry.first.append('\n')
            }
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

                val hasReadSms = ContextCompat.checkSelfPermission(
                    appContext,
                    Manifest.permission.READ_SMS
                ) == PackageManager.PERMISSION_GRANTED
                if (hasReadSms) {
                    delay(650L)
                    val recent = SmsInboxImporter.readInboxMessages(appContext, limit = 20)
                    if (recent.isNotEmpty()) {
                        repository.ingestSmsMessages(recent)
                    }
                }
            } catch (_: Exception) {
                // Keep receiver resilient on OEM SMS quirks
            } finally {
                pendingResult.finish()
            }
        }
    }
}
