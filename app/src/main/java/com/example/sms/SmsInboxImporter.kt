package com.example.sms

import android.content.Context
import android.provider.Telephony
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class RawInboxSms(
    val sender: String,
    val body: String,
    val timestampMillis: Long
)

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

    suspend fun readRecentInboxDetails(
        context: Context,
        limit: Int = 15
    ): Pair<Int, List<RawInboxSms>> =
        withContext(Dispatchers.IO) {
            var totalCount = 0
            val result = mutableListOf<RawInboxSms>()
            val projection = arrayOf(
                Telephony.Sms.ADDRESS,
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
                totalCount = c.count
                val senderIdx = c.getColumnIndex(Telephony.Sms.ADDRESS)
                val bodyIdx = c.getColumnIndex(Telephony.Sms.BODY)
                val dateIdx = c.getColumnIndex(Telephony.Sms.DATE)
                if (bodyIdx >= 0) {
                    while (c.moveToNext() && result.size < limit) {
                        val sender = if (senderIdx >= 0) c.getString(senderIdx) ?: "" else ""
                        val body = c.getString(bodyIdx) ?: continue
                        val timestamp = if (dateIdx >= 0) c.getLong(dateIdx) else System.currentTimeMillis()
                        result.add(RawInboxSms(sender = sender, body = body, timestampMillis = timestamp))
                    }
                }
            }
            totalCount to result
        }
}
