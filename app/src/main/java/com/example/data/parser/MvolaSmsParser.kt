package com.example.data.parser

import com.example.data.local.OperatorType
import com.example.data.local.TransactionType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

data class ParsedSms(
    val operator: OperatorType,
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
    val needsValidation: Boolean,
    val rawSms: String
)

object MvolaSmsParser {

    // --- MVola Patterns ---
    private val mvolaDepotRegex = Regex(
        """Vous\s+avez\s+cr[eé]dit[eé]\s+(.+?)\s*\((\d{8,13})\)\s+de\s+([\d \u00A0\u202F]+?)\s*Ar\s+le\s+(\d{2}/\d{2}/\d{2,4})\s+[aà]\s+(\d{2}:\d{2})""",
        RegexOption.IGNORE_CASE
    )

    private val mvolaRetraitRegex = Regex(
        """([\d \u00A0\u202F]+?)\s*Ar\s+re[cç]u\s+de\s+(.+?)\s+\(?(\d{8,13})\)?\s+le\s+(\d{2}/\d{2}/\d{2,4})\s+[aà]\s+(\d{2}:\d{2})""",
        RegexOption.IGNORE_CASE
    )

    private val mvolaFahanaRegex = Regex(
        """Achat\s+de\s+cr[eé]dit\s+(.+?)\s+r[eé]ussi\s*:\s*([\d \u00A0\u202F]+?)\s*Ar\s+pour\s+\(?(\d{8,13})\)?""",
        RegexOption.IGNORE_CASE
    )

    // --- Orange Money Patterns ---
    private val orangeDepotRegex = Regex(
        """D[eé]p[oô]t\s+de\s+([\d \u00A0\u202F.,]+?)\s*Ar\s+vers\s+le\s+(\*?\d{8,13})\s+r[eé]ussi""",
        RegexOption.IGNORE_CASE
    )

    private val orangeRetraitRegex = Regex(
        """Retrait\s+de\s+(\*?\d{8,13})\s+r[eé]ussi\.\s*Montant\s*:?\s*([\d \u00A0\u202F.,]+?)\s*Ar""",
        RegexOption.IGNORE_CASE
    )

    private val orangeFahanaRegex = Regex(
        """Votre\s+achat\s+de\s+cr[eé]dit\s+([A-Za-z0-9]+)\s+de\s+([\d \u00A0\u202F.,]+?)\s*Ar\s+est\s+r[eé]ussi""",
        RegexOption.IGNORE_CASE
    )

    private val orangeFactureRegex = Regex(
        """Paiement\s+([A-Za-z0-9_+\s]+?)\s+r[eé]ussi\s*,?\s*Numero\s*:?\s*([A-Za-z0-9-]+).*?\bde\s+([\d \u00A0\u202F.,]+?)\s*Ar(?:\s+Nom\s*:?\s*([^.]+?))?(?=\s*\.|\s*Commission|\s*Nouveau|\s*Solde|\s*Trans|$)""",
        RegexOption.IGNORE_CASE
    )

    // --- Airtel Money Patterns ---
    private val airtelDepotRegex = Regex(
        """D[eé]p[oô]t\s+de\s+Ar\s*([\d \u00A0\u202F.,]+?)\s+pour\s+(.+?)\s+(\*?\d{8,13})\b""",
        RegexOption.IGNORE_CASE
    )

    private val airtelRetraitRegex = Regex(
        """Vous\s+avez\s+re[cç]u\s+([\d \u00A0\u202F.,]+?)\s*Ar\s+de\s+(.+?)\s+avec\s+commission\s+([\d \u00A0\u202F.,]+?)\s*Ar""",
        RegexOption.IGNORE_CASE
    )

    private val airtelFahanaRegex = Regex(
        """Recharge\s+de\s+([\d \u00A0\u202F.,]+?)\s*Ar\s+envoy[eé]e?\s+au\s+(\*?\d{8,13})""",
        RegexOption.IGNORE_CASE
    )

    // --- Common Field Patterns ---
    private val dateTimeRegex = Regex(
        """le\s+(\d{2}/\d{2}/\d{2,4})\s+[aà]\s+(\d{2}:\d{2})""",
        RegexOption.IGNORE_CASE
    )

    private val bonusOrCommissionRegex = Regex(
        """(?:Bonus|Commission)\s*:?\s*([\d \u00A0\u202F.,]+?)\s*Ar""",
        RegexOption.IGNORE_CASE
    )

    private val soldeRegex = Regex(
        """(?:Nouveau\s+)?Solde(?:\s+MVola)?\s*(?::|est)?\s*(?:Ar\s*)?([\d \u00A0\u202F.,]+?)(?:\s*Ar)?(?=\.|\s+(?:Frais|Ref|Trans|ID)\b|$)""",
        RegexOption.IGNORE_CASE
    )

    private val fraisRegex = Regex(
        """Frais\s*:\s*([\d \u00A0\u202F.,]+?)\s*Ar""",
        RegexOption.IGNORE_CASE
    )

    private val refRegex = Regex(
        """(?:Trans\s*Id|Ref|ID)\s*:?\s*([A-Za-z0-9._-]+)""",
        RegexOption.IGNORE_CASE
    )

    private val transIdDateTimeRegex = Regex(
        """^[A-Z]{2}(\d{2})(\d{2})(\d{2})\.(\d{2})(\d{2})\.""",
        RegexOption.IGNORE_CASE
    )

    private val blockStartRegex = Regex(
        """(?:^|[\r\n]+|\.\s+)\s*(?=Vous\s+avez\s+cr[eé]dit[eé]\b|[\d \u00A0\u202F]+\s*Ar\s+re[cç]u\s+de\b|Achat\s+de\s+cr[eé]dit\b|D[eé]p[oô]t\s+de\b|Retrait\s+de\b|Votre\s+achat\s+de\s+cr[eé]dit\b|Paiement\s+[A-Za-z0-9]+\s+r[eé]ussi\b|Recharge\s+de\b|Vous\s+avez\s+re[cç]u\b)""",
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

        val extractedRef = refRegex.find(normalized)?.groupValues?.get(1)?.trim()?.trimEnd('.')
        val bonusI = bonusOrCommissionRegex.find(normalized)?.groupValues?.get(1)?.let(::parseAmount) ?: 0L
        val solde = soldeRegex.find(normalized)?.groupValues?.get(1)?.let(::parseAmount) ?: 0L
        val fraisJ = fraisRegex.find(normalized)?.groupValues?.get(1)?.let(::parseAmount) ?: 0L

        // 1. MVola Dépôt
        mvolaDepotRegex.find(normalized)?.let { match ->
            val refId = extractedRef?.takeIf { it.isNotEmpty() } ?: return null
            val name = match.groupValues[1].trim()
            val phone = match.groupValues[2].trim()
            val amountH = parseAmount(match.groupValues[3]) ?: return null
            val dateText = match.groupValues[4].trim()
            val timeText = match.groupValues[5].trim()
            val timestamp = parseDateTimeToMillis(dateText, timeText, fallbackTimestampMillis)
            return ParsedSms(
                operator = OperatorType.MVOLA,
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
                needsValidation = false,
                rawSms = trimmed
            )
        }

        // 2. MVola Retrait
        mvolaRetraitRegex.find(normalized)?.let { match ->
            val refId = extractedRef?.takeIf { it.isNotEmpty() } ?: return null
            val amountH = parseAmount(match.groupValues[1]) ?: return null
            val name = match.groupValues[2].trim()
            val phone = match.groupValues[3].trim()
            val dateText = match.groupValues[4].trim()
            val timeText = match.groupValues[5].trim()
            val timestamp = parseDateTimeToMillis(dateText, timeText, fallbackTimestampMillis)
            return ParsedSms(
                operator = OperatorType.MVOLA,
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
                needsValidation = false,
                rawSms = trimmed
            )
        }

        // 3. MVola Fahana
        mvolaFahanaRegex.find(normalized)?.let { match ->
            val refId = extractedRef?.takeIf { it.isNotEmpty() } ?: return null
            val operator = match.groupValues[1].trim()
            val amountH = parseAmount(match.groupValues[2]) ?: return null
            val phone = match.groupValues[3].trim()
            val (dateText, timeText, timestamp) = resolveDateTime(normalized, refId, fallbackTimestampMillis)
            return ParsedSms(
                operator = OperatorType.MVOLA,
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
                needsValidation = false,
                rawSms = trimmed
            )
        }

        // 4. Orange Money Dépôt (needs validation because Frais J is not in SMS)
        orangeDepotRegex.find(normalized)?.let { match ->
            val refId = extractedRef?.takeIf { it.isNotEmpty() } ?: return null
            val amountH = parseAmount(match.groupValues[1]) ?: return null
            val phone = match.groupValues[2].trim()
            val (dateText, timeText, timestamp) = resolveDateTime(normalized, refId, fallbackTimestampMillis)
            return ParsedSms(
                operator = OperatorType.ORANGE_MONEY,
                type = TransactionType.DEPOT,
                refId = refId,
                solde = solde,
                name = "Dépôt Orange",
                phoneNumber = phone,
                dateText = dateText,
                timeText = timeText,
                timestampMillis = timestamp,
                amountH = amountH,
                bonusI = bonusI,
                fraisJ = 0L,
                needsValidation = true,
                rawSms = trimmed
            )
        }

        // 5. Orange Money Retrait
        orangeRetraitRegex.find(normalized)?.let { match ->
            val refId = extractedRef?.takeIf { it.isNotEmpty() } ?: return null
            val phone = match.groupValues[1].trim()
            val amountH = parseAmount(match.groupValues[2]) ?: return null
            val (dateText, timeText, timestamp) = resolveDateTime(normalized, refId, fallbackTimestampMillis)
            return ParsedSms(
                operator = OperatorType.ORANGE_MONEY,
                type = TransactionType.RETRAIT,
                refId = refId,
                solde = solde,
                name = "Retrait Orange",
                phoneNumber = phone,
                dateText = dateText,
                timeText = timeText,
                timestampMillis = timestamp,
                amountH = amountH,
                bonusI = bonusI,
                fraisJ = 0L,
                needsValidation = false,
                rawSms = trimmed
            )
        }

        // 6. Orange Money Fahana (Tombony I = 4% of amountH when not present in SMS)
        orangeFahanaRegex.find(normalized)?.let { match ->
            val refId = extractedRef?.takeIf { it.isNotEmpty() } ?: return null
            val telco = match.groupValues[1].trim()
            val amountH = parseAmount(match.groupValues[2]) ?: return null
            val (dateText, timeText, timestamp) = resolveDateTime(normalized, refId, fallbackTimestampMillis)
            val computedBonus = if (bonusI > 0L) bonusI else (amountH * 4L + 50L) / 100L
            return ParsedSms(
                operator = OperatorType.ORANGE_MONEY,
                type = TransactionType.FAHANA,
                refId = refId,
                solde = solde,
                name = "Fahana $telco",
                phoneNumber = telco,
                dateText = dateText,
                timeText = timeText,
                timestampMillis = timestamp,
                amountH = amountH,
                bonusI = computedBonus,
                fraisJ = 0L,
                needsValidation = false,
                rawSms = trimmed
            )
        }

        // 7. Orange Money Facture (e.g. Paiement JIRAMA)
        orangeFactureRegex.find(normalized)?.let { match ->
            val biller = match.groupValues[1].trim()
            val numero = match.groupValues[2].trim()
            val amountH = parseAmount(match.groupValues[3]) ?: return null
            val clientName = match.groupValues[4].trim().ifEmpty { biller }
            val refId = extractedRef?.takeIf { it.isNotEmpty() } ?: "FACT-$numero-$amountH"
            val (dateText, timeText, timestamp) = resolveDateTime(normalized, refId, fallbackTimestampMillis)
            return ParsedSms(
                operator = OperatorType.ORANGE_MONEY,
                type = TransactionType.FACTURE,
                refId = refId,
                solde = solde,
                name = "$biller • $clientName",
                phoneNumber = numero,
                dateText = dateText,
                timeText = timeText,
                timestampMillis = timestamp,
                amountH = amountH,
                bonusI = bonusI,
                fraisJ = 0L,
                needsValidation = false,
                rawSms = trimmed
            )
        }

        // 8. Airtel Money Dépôt (needs validation because Frais J is not in SMS)
        airtelDepotRegex.find(normalized)?.let { match ->
            val refId = extractedRef?.takeIf { it.isNotEmpty() } ?: return null
            val amountH = parseAmount(match.groupValues[1]) ?: return null
            val name = match.groupValues[2].trim()
            val phone = normalizeAirtelPhone(match.groupValues[3].trim())
            val (dateText, timeText, timestamp) = resolveDateTime(normalized, refId, fallbackTimestampMillis)
            return ParsedSms(
                operator = OperatorType.AIRTEL_MONEY,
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
                fraisJ = 0L,
                needsValidation = true,
                rawSms = trimmed
            )
        }

        // 9. Airtel Money Fahana (Recharge)
        airtelFahanaRegex.find(normalized)?.let { match ->
            val refId = extractedRef?.takeIf { it.isNotEmpty() } ?: return null
            val amountH = parseAmount(match.groupValues[1]) ?: return null
            val phone = normalizeAirtelPhone(match.groupValues[2].trim())
            val (dateText, timeText, timestamp) = resolveDateTime(normalized, refId, fallbackTimestampMillis)
            return ParsedSms(
                operator = OperatorType.AIRTEL_MONEY,
                type = TransactionType.FAHANA,
                refId = refId,
                solde = solde,
                name = "Fahana Airtel",
                phoneNumber = phone,
                dateText = dateText,
                timeText = timeText,
                timestampMillis = timestamp,
                amountH = amountH,
                bonusI = bonusI,
                fraisJ = 0L,
                needsValidation = false,
                rawSms = trimmed
            )
        }

        // 10. Airtel Money Retrait ("Vous avez recu ... Ar de *37868727 avec commission ...")
        airtelRetraitRegex.find(normalized)?.let { match ->
            val refId = extractedRef?.takeIf { it.isNotEmpty() } ?: return null
            val amountH = parseAmount(match.groupValues[1]) ?: return null
            val senderRaw = match.groupValues[2].trim()
            val commission = parseAmount(match.groupValues[3]) ?: bonusI
            val phoneMatch = Regex("""(\*?\d{8,13})""").find(senderRaw)
            val phone = phoneMatch?.groupValues?.get(1)?.let(::normalizeAirtelPhone) ?: senderRaw
            val name = phoneMatch?.let {
                senderRaw.removeRange(it.range).trim().ifEmpty { "Retrait Airtel" }
            } ?: senderRaw
            val (dateText, timeText, timestamp) = resolveDateTime(normalized, refId, fallbackTimestampMillis)
            return ParsedSms(
                operator = OperatorType.AIRTEL_MONEY,
                type = TransactionType.RETRAIT,
                refId = refId,
                solde = solde,
                name = name,
                phoneNumber = phone,
                dateText = dateText,
                timeText = timeText,
                timestampMillis = timestamp,
                amountH = amountH,
                bonusI = commission,
                fraisJ = 0L,
                needsValidation = false,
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

    private fun resolveDateTime(
        normalizedSms: String,
        refId: String,
        fallbackMillis: Long
    ): Triple<String, String, Long> {
        dateTimeRegex.find(normalizedSms)?.let { match ->
            val dateText = match.groupValues[1].trim()
            val timeText = match.groupValues[2].trim()
            val millis = parseDateTimeToMillis(dateText, timeText, fallbackMillis)
            return Triple(dateText, timeText, millis)
        }

        transIdDateTimeRegex.find(refId)?.let { match ->
            val yy = match.groupValues[1]
            val mm = match.groupValues[2]
            val dd = match.groupValues[3]
            val hh = match.groupValues[4]
            val min = match.groupValues[5]
            val dateText = "$dd/$mm/$yy"
            val timeText = "$hh:$min"
            val millis = parseDateTimeToMillis(dateText, timeText, fallbackMillis)
            return Triple(dateText, timeText, millis)
        }

        return Triple(formatDate(fallbackMillis), formatTime(fallbackMillis), fallbackMillis)
    }

    internal fun normalizeAirtelPhone(raw: String): String {
        val cleaned = raw.trim()
        return when {
            cleaned.startsWith("*") && cleaned.length == 9 -> {
                // Airtel masks leading "03" as "*", leaving e.g. *31602733 or *51602733 -> 0331602733 / 0351602733
                "03" + cleaned.drop(1)
            }
            cleaned.length == 9 && (cleaned.startsWith("3") || cleaned.startsWith("5")) -> {
                "0$cleaned"
            }
            else -> cleaned
        }
    }

    internal fun parseAmount(raw: String): Long? {
        val compact = raw.replace(" ", "").replace("\u00A0", "").replace("\u202F", "").replace(",", ".")
        if (compact.isEmpty()) return null
        val decimalMatch = Regex("""^(\d+)\.(\d{1,2})$""").matchEntire(compact)
        if (decimalMatch != null) {
            return compact.toDoubleOrNull()?.roundToLong()
        }
        val digitsOnly = compact.filter { it.isDigit() }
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
