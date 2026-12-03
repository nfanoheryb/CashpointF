package com.example.data.parser

import com.example.data.local.TransactionType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ParsedSms(
    val type: TransactionType,
    val refId: String,
    val solde: Long,
    val name: String,
    val phoneNumber: String,
    val dateText: String,
    val timeText: String,
    val timestampMillis: Long,
    val amountH: Long,
    val bonusI: Long,
    val fraisJ: Long,
    val rawSms: String
)

object MvolaSmsParser {

    private val depotRegex = Regex(
        """Vous\s+avez\s+cr[eé]dit[eé]\s+(.+?)\s*\((\d{8,13})\)\s+de\s+([\d \u00A0\u202F]+?)\s*Ar\s+le\s+(\d{2}/\d{2}/\d{2,4})\s+[aà]\s+(\d{2}:\d{2})""",
        RegexOption.IGNORE_CASE
    )

    private val retraitRegex = Regex(
        """([\d \u00A0\u202F]+?)\s*Ar\s+re[cç]u\s+de\s+(.+?)\s+\(?(\d{8,13})\)?\s+le\s+(\d{2}/\d{2}/\d{2,4})\s+[aà]\s+(\d{2}:\d{2})""",
        RegexOption.IGNORE_CASE
    )

    private val fahanaRegex = Regex(
        """Achat\s+de\s+cr[eé]dit\s+(.+?)\s+r[eé]ussi\s*:\s*([\d \u00A0\u202F]+?)\s*Ar\s+pour\s+\(?(\d{8,13})\)?""",
        RegexOption.IGNORE_CASE
    )

    private val dateTimeRegex = Regex(
        """le\s+(\d{2}/\d{2}/\d{2,4})\s+[aà]\s+(\d{2}:\d{2})""",
        RegexOption.IGNORE_CASE
    )

    private val bonusRegex = Regex(
        """Bonus\s*:\s*([\d \u00A0\u202F]+?)\s*Ar""",
        RegexOption.IGNORE_CASE
    )

    private val soldeRegex = Regex(
        """Solde(?:\s+MVola)?\s*:\s*([\d \u00A0\u202F]+?)\s*Ar""",
        RegexOption.IGNORE_CASE
    )

    private val fraisRegex = Regex(
        """Frais\s*:\s*([\d \u00A0\u202F]+?)\s*Ar""",
        RegexOption.IGNORE_CASE
    )

    private val refRegex = Regex(
        """Ref\s*:\s*([A-Za-z0-9-]+)""",
        RegexOption.IGNORE_CASE
    )

    private val blockStartRegex = Regex(
        """(?:^|[\r\n]+|\.\s+)\s*(?=Vous\s+avez\s+cr[eé]dit[eé]\b|[\d \u00A0\u202F]+\s*Ar\s+re[cç]u\s+de\b|Achat\s+de\s+cr[eé]dit\b)""",
        RegexOption.IGNORE_CASE
    )

    fun parseSingle(
        rawText: String,
        fallbackTimestampMillis: Long = System.currentTimeMillis()
    ): ParsedSms? {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return null
        val normalized = trimmed
            .replace('\u00A0', ' ')
            .replace('\u202F', ' ')
            .replace(Regex("""\s+"""), " ")

        val refId = refRegex.find(normalized)?.groupValues?.get(1)?.trim()?.trimEnd('.')
            ?: return null
        if (refId.isEmpty()) return null

        val bonusI = bonusRegex.find(normalized)?.groupValues?.get(1)?.let(::parseAmount) ?: 0L
        val solde = soldeRegex.find(normalized)?.groupValues?.get(1)?.let(::parseAmount) ?: 0L
        val fraisJ = fraisRegex.find(normalized)?.groupValues?.get(1)?.let(::parseAmount) ?: 0L

        depotRegex.find(normalized)?.let { match ->
            val name = match.groupValues[1].trim()
            val phone = match.groupValues[2].trim()
            val amountH = parseAmount(match.groupValues[3]) ?: return null
            val dateText = match.groupValues[4].trim()
            val timeText = match.groupValues[5].trim()
            val timestamp = parseDateTimeToMillis(dateText, timeText, fallbackTimestampMillis)
            return ParsedSms(
                type = TransactionType.DEPOT,
                refId = refId,
                solde = solde,
                name = name,
                phoneNumber = phone,
                dateText = dateText,
                timeText = timeText,
                timestampMillis = timestamp,
                amountH = amountH,
                bonusI = bonusI,
                fraisJ = fraisJ,
                rawSms = trimmed
            )
        }

        retraitRegex.find(normalized)?.let { match ->
            val amountH = parseAmount(match.groupValues[1]) ?: return null
            val name = match.groupValues[2].trim()
            val phone = match.groupValues[3].trim()
            val dateText = match.groupValues[4].trim()
            val timeText = match.groupValues[5].trim()
            val timestamp = parseDateTimeToMillis(dateText, timeText, fallbackTimestampMillis)
            return ParsedSms(
                type = TransactionType.RETRAIT,
                refId = refId,
                solde = solde,
                name = name,
                phoneNumber = phone,
                dateText = dateText,
                timeText = timeText,
                timestampMillis = timestamp,
                amountH = amountH,
                bonusI = bonusI,
                fraisJ = 0L,
                rawSms = trimmed
            )
        }

        fahanaRegex.find(normalized)?.let { match ->
            val operator = match.groupValues[1].trim()
            val amountH = parseAmount(match.groupValues[2]) ?: return null
            val phone = match.groupValues[3].trim()
            val embeddedDateTime = dateTimeRegex.find(normalized)
            val dateText: String
            val timeText: String
            val timestamp: Long
            if (embeddedDateTime != null) {
                dateText = embeddedDateTime.groupValues[1].trim()
                timeText = embeddedDateTime.groupValues[2].trim()
                timestamp = parseDateTimeToMillis(dateText, timeText, fallbackTimestampMillis)
            } else {
                dateText = formatDate(fallbackTimestampMillis)
                timeText = formatTime(fallbackTimestampMillis)
                timestamp = fallbackTimestampMillis
            }
            return ParsedSms(
                type = TransactionType.FAHANA,
                refId = refId,
                solde = solde,
                name = "Fahana $operator",
                phoneNumber = phone,
                dateText = dateText,
                timeText = timeText,
                timestampMillis = timestamp,
                amountH = amountH,
                bonusI = bonusI,
                fraisJ = fraisJ,
                rawSms = trimmed
            )
        }

        return null
    }

    fun parseBatch(
        rawBatchText: String,
        fallbackTimestampMillis: Long = System.currentTimeMillis()
    ): List<ParsedSms> {
        val trimmed = rawBatchText.trim()
        if (trimmed.isEmpty()) return emptyList()

        val starts = blockStartRegex.findAll(trimmed)
            .map { it.range.last + 1 }
            .distinct()
            .sorted()
            .toList()

        if (starts.isEmpty()) {
            return listOfNotNull(parseSingle(trimmed, fallbackTimestampMillis))
        }

        val chunks = mutableListOf<String>()
        for (i in starts.indices) {
            val start = starts[i].coerceIn(0, trimmed.length)
            val end = if (i + 1 < starts.size) starts[i + 1] else trimmed.length
            if (start < end) {
                chunks.add(trimmed.substring(start, end).trim())
            }
        }
        return chunks.mapNotNull { parseSingle(it, fallbackTimestampMillis) }
    }

    internal fun parseAmount(raw: String): Long? {
        val digitsOnly = raw.filter { it.isDigit() }
        return digitsOnly.toLongOrNull()
    }

    internal fun parseDateTimeToMillis(
        dateText: String,
        timeText: String,
        fallbackMillis: Long
    ): Long {
        val combined = "$dateText $timeText"
        val pattern = if (dateText.length == 8) "dd/MM/yy HH:mm" else "dd/MM/yyyy HH:mm"
        return try {
            val sdf = SimpleDateFormat(pattern, Locale.FRANCE).apply {
                isLenient = false
            }
            sdf.parse(combined)?.time ?: fallbackMillis
        } catch (_: Exception) {
            fallbackMillis
        }
    }

    fun formatDate(millis: Long): String {
        val sdf = SimpleDateFormat("dd/MM/yy", Locale.FRANCE)
        return sdf.format(Date(millis))
    }

    fun formatTime(millis: Long): String {
        val sdf = SimpleDateFormat("HH:mm", Locale.FRANCE)
        return sdf.format(Date(millis))
    }
}
