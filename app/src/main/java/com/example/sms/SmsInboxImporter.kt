package com.example.sms

import android.content.Context
import android.provider.Telephony
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object SmsInboxImporter {

    suspend fun readInboxMessages(
        context: Context,
        limit: Int? = null
    ): List<Pair<String, Long>> =
        withContext(Dispatchers.IO) {
            val result = mutableListOf<Pair<String, Long>>()
            val projection = arrayOf(
                Telephony.Sms.BODY,
                Telephony.Sms.DATE
            )
            val cursor = context.contentResolver.query(
                Telephony.Sms.Inbox.CONTENT_URI,
                projection,
                null,
                null,
                "${Telephony.Sms.DATE} DESC"
            )
            cursor?.use { c ->
                val bodyIdx = c.getColumnIndex(Telephony.Sms.BODY)
                val dateIdx = c.getColumnIndex(Telephony.Sms.DATE)
                if (bodyIdx >= 0) {
                    while (c.moveToNext()) {
                        val body = c.getString(bodyIdx) ?: continue
                        val timestamp = if (dateIdx >= 0) c.getLong(dateIdx) else System.currentTimeMillis()
                        result.add(body to timestamp)
                        if (limit != null && result.size >= limit) break
                    }
                }
            }
            result
        }
}
