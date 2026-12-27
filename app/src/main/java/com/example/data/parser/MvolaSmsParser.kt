package com.example.data.parser

import com.example.data.local.OperatorType
import com.example.data.local.TransactionType
import java.text.SimpleDateFormat
import java.util.Calendar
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
        """Vous\s+avez\s+cr[eé]dit[eé]\s+(.+?)\s*\(?(\+?\d{8,13})\)?\s+de\s+([\d \u00A0\u202F.,]+?)\s*Ar\s+le\s+(\d{1,2}[/-]\d{1,2}[/-]\d{2,4})\s+[aà]\s+(\d{1,2}[:hH]\d{2})""",
        RegexOption.IGNORE_CASE
    )

    private val mvolaRecuRegex = Regex(
        """([\d \u00A0\u202F.,]+?)\s*Ar\s+re[cç]u\s+de\s+(?:(.+?)\s+)?\(?(\+?\d{8,13})\)?\s+le\s+(\d{1,2}[/-]\d{1,2}[/-]\d{2,4})\s+[aà]\s+(\d{1,2}[:hH]\d{2})""",
        RegexOption.IGNORE_CASE
    )

    private val mvolaTransfertEnvoiRegex = Regex(
        """([\d \u00A0\u202F.,]+?)\s*Ar\s+envoy[eé]\s+[aà]\s+(?:(.+?)\s+)?\(?(\+?\d{8,13})\)?\s+le\s+(\d{1,2}[/-]\d{1,2}[/-]\d{2,4})\s+[aà]\s+(\d{1,2}[:hH]\d{2})""",
        RegexOption.IGNORE_CASE
    )

    private val mvolaFactureRegex = Regex(
        """([\d \u00A0\u202F.,]+?)\s*Ar\s+envoy[eé]\s+[aà]\s+(.+?)\s+le\s+(\d{1,2}[/-]\d{1,2}[/-]\d{2,4})\s+[aà]\s+(\d{1,2}[:hH]\d{2})""",
        RegexOption.IGNORE_CASE
    )

    private val mvolaFahanaRegex = Regex(
        """Achat\s+de\s+cr[eé]dit\s+(.+?)\s+r[eé]ussi\s*:\s*([\d \u00A0\u202F.,]+?)\s*Ar\s+pour\s+\(?(\+?\d{8,13})\)?""",
        RegexOption.IGNORE_CASE
    )

    // --- Orange Money Patterns ---
    private val orangeDepotRegex = Regex(
        """(?:Votre\s+|Vous\s+avez\s+effectu[eé]\s+un\s+)?d[eé]p[oô]t\s+de\s+(?:Ar\s*([\d \u00A0\u202F.,]+)|([\d \u00A0\u202F.,]+?)\s*Ar)\s+(?:vers|au|sur)\s+(?:le\s+)?(?:([^.\d]+?)\s+)?\(?(\*?\+?\d{8,13})\)?(?:\s+(?:est\s+)?r[eé]ussi)?""",
        RegexOption.IGNORE_CASE
    )

    private val orangeDepotPourRegex = Regex(
        """(?:Votre\s+|Vous\s+avez\s+effectu[eé]\s+un\s+)?d[eé]p[oô]t\s+de\s+([\d \u00A0\u202F.,]+?)\s*Ar\s+pour\s+(?:([^.\d()]+?)\s+)?\(?(\+?\d{8,13})\)?(?:\s+(?:est\s+)?r[eé]ussi)?""",
        RegexOption.IGNORE_CASE
    )

    private val orangeDepotAltRegex = Regex(
        """(?:Votre\s+)?d[eé]p[oô]t\s+(?:de|vers|au|sur)\s+(?:le\s+)?(\*?\+?\d{8,13})\s+(?:est\s+)?r[eé]ussi\b.*?Montant\s*:?\s*(?:Ar\s*([\d \u00A0\u202F.,]+)|([\d \u00A0\u202F.,]+?)\s*Ar)""",
        RegexOption.IGNORE_CASE
    )

    private val orangeRetraitRegex = Regex(
        """Retrait\s+de\s+(?:[^.\d()]+?\s+)?\(?(\*?\+?\d{8,13})\)?\s+r[eé]ussi[.,]?\s*Montant\s*:?\s*(?:Ar\s*([\d \u00A0\u202F.,]+)|([\d \u00A0\u202F.,]+?)\s*Ar)""",
        RegexOption.IGNORE_CASE
    )

    private val orangeFahanaRegex = Regex(
        """(?:Votre\s+)?achat\s+de\s+cr[eé]dit\s+([A-Za-z0-9 ]+?)\s+de\s+(?:Ar\s*([\d \u00A0\u202F.,]+)|([\d \u00A0\u202F.,]+?)\s*Ar)\s+(?:est\s+)?r[eé]ussi""",
        RegexOption.IGNORE_CASE
    )

    private val orangeFactureRegex = Regex(
        """Paiement\s+([A-Za-z0-9_+\s]+?)\s+r[eé]ussi\s*,?\s*Numero\s*:?\s*([A-Za-z0-9-]+).*?\bde\s+([\d \u00A0\u202F.,]+?)\s*Ar(?:\s+Nom\s*:?\s*([^.]+?))?(?=\s*\.|\s*Comm?iss?ion|\s*Nouveau|\s*Solde|\s*Trans|$)""",
        RegexOption.IGNORE_CASE
    )

    private val orangeTransfertEnvoiRegex = Regex(
        """(?:Votre\s+)?transfert\s+de\s+(?:Ar\s*([\d \u00A0\u202F.,]+)|([\d \u00A0\u202F.,]+?)\s*Ar)\s+(?:vers|au|[aà])\s+(?:le\s+)?(?:[^()]+?\s+)?\(?(\*?\+?\d{8,13})\)?\s+(?:est\s+)?r[eé]ussi""",
        RegexOption.IGNORE_CASE
    )

    private val orangeTransfertRecuRegex = Regex(
        """Vous\s+avez\s+re[cç]u\s+un\s+transfert\s+de\s+(?:Ar\s*([\d \u00A0\u202F.,]+)|([\d \u00A0\u202F.,]+?)\s*Ar)\s+(?:venant\s+du|du|de)\s+(?:[^()]+?\s+)?\(?(\*?\+?\d{8,13})\)?\b""",
        RegexOption.IGNORE_CASE
    )

    // --- Airtel Money Patterns ---
    private val airtelDepotRegex = Regex(
        """D[eé]p[oô]t\s+de\s+Ar\s*([\d \u00A0\u202F.,]+?)\s+pour\s+(?:(.+?)\s+)?\(?(\*?\+?\d{8,13})\)?\b""",
        RegexOption.IGNORE_CASE
    )

    private val airtelRetraitRegex = Regex(
        """Vous\s+avez\s+re[cç]u\s+([\d \u00A0\u202F.,]+?)\s*Ar\s+de\s+(.+?)\s+avec\s+commission\s+([\d \u00A0\u202F.,]+?)\s*Ar""",
        RegexOption.IGNORE_CASE
    )

    private val airtelFahanaRegex = Regex(
        """Recharge\s+de\s+([\d \u00A0\u202F.,]+?)\s*Ar\s+envoy[eé]e?\s+(?:au|vers)\s+\(?(\*?\+?\d{8,13})\)?""",
        RegexOption.IGNORE_CASE
    )

    private val airtelTransfertEnvoiRegex = Regex(
        """Vous\s+avez\s+transf[eé]r[eé]\s+(?:Ar\s*([\d \u00A0\u202F.,]+)|([\d \u00A0\u202F.,]+?)\s*Ar)\s+(?:au|vers|[aà])\s+(?:[^()]+?\s+)?\(?(\*?\+?\d{8,13})\)?\b""",
        RegexOption.IGNORE_CASE
    )

    private val airtelTransfertRecuRegex = Regex(
        """Vous\s+avez\s+re[cç]u\s+(?:Ar\s*([\d \u00A0\u202F.,]+)|([\d \u00A0\u202F.,]+?)\s*Ar)\s+(?:du|de)\s+(?:[^()]+?\s+)?\(?(\*?\+?\d{8,13})\)?\b""",
        RegexOption.IGNORE_CASE
    )

    // --- Common Field Patterns ---
    private val dateTimeRegex = Regex(
        """le\s+(\d{1,2}[/-]\d{1,2}[/-]\d{2,4})\s+[aà]\s+(\d{1,2}[:hH]\d{2})""",
        RegexOption.IGNORE_CASE
    )

    private val bonusOrCommissionRegex = Regex(
        """(?:Bonus|Comm?iss?ion)\s*:?\s*(?:Ar\s*([\d \u00A0\u202F.,]+)|([\d \u00A0\u202F.,]+?)\s*Ar)""",
        RegexOption.IGNORE_CASE
    )

    private val soldeRegex = Regex(
        """(?:(?:Nouveau|Votre)\s+)?Solde(?:\s+(?:MVola|restant|disponible))?\s*(?::|est)?\s*(?:Ar\s*([\d \u00A0\u202F.,]+)|([\d \u00A0\u202F.,]+?)\s*Ar(?=\.|\s+(?:Frais|Ref|Trans|Transaction|ID)\b|$)|([\d \u00A0\u202F.,]+?)(?=\.|\s+(?:Frais|Ref|Trans|Transaction|ID)\b|$))""",
        RegexOption.IGNORE_CASE
    )

    private val fraisRegex = Regex(
        """Frais\s*:?\s*(?:Ar\s*([\d \u00A0\u202F.,]+)|([\d \u00A0\u202F.,]+?)\s*Ar)""",
        RegexOption.IGNORE_CASE
    )

    private val raisonRegex = Regex(
        """Raison\s*:\s*([^.]+?)(?=\.\s*|\s*Solde|\s*Ref|$)""",
        RegexOption.IGNORE_CASE
    )

    private val refRegex = Regex(
        """\b(?:ID\s+Transaction|Transaction\s+ID|Trans\s*\.?\s*Id|Txn\s*\.?\s*Id|TID|Ref(?:erence)?|ID)\b\s*[:.#=-]?\s*([A-Za-z0-9._-]+)""",
        RegexOption.IGNORE_CASE
    )

    private val trailingOperatorTagRegex = Regex(
        """\.(?:Orange|Airtel|MVola)$""",
        RegexOption.IGNORE_CASE
    )

    private val transIdDateTimeRegex = Regex(
        """^[A-Z]{2}(\d{2})(\d{2})(\d{2})\.(\d{2})(\d{2})\.""",
        RegexOption.IGNORE_CASE
    )

    private val blockStartRegex = Regex(
        """(?:^|[\r\n]+|\.\s+|(?:Ref|ID|Trans\s?Id|Txn\s?Id|TID)[:.#=\s]+[A-Za-z0-9._-]+\s+)\s*(?=Vous\s+avez\s+cr[eé]dit[eé]\b|Vous\s+avez\s+transf[eé]r[eé]\b|Vous\s+avez\s+re[cç]u\b|Vous\s+avez\s+effectu[eé]\s+un\s+d[eé]p[oô]t\b|(?:Votre\s+)?d[eé]p[oô]t\s+de\b|(?:Votre\s+)?transfert\s+de\b|(?:Votre\s+)?achat\s+de\s+cr[eé]dit\b|[\d \u00A0\u202F.,]+\s*Ar\s+(?:re[cç]u\s+de|envoy[eé]\s+[aà])\b|Achat\s+de\s+cr[eé]dit\b|Retrait\s+de\b|Paiement\s+[A-Za-z0-9_+ ]{1,30}?\s+r[eé]ussi\b|Recharge\s+de\b)""",
        RegexOption.IGNORE_CASE
    )

    private fun extractMatchedAmount(match: MatchResult?): Long? {
        if (match == null) return null
        val raw = match.groupValues.drop(1).firstOrNull { it.isNotBlank() } ?: return null
        return parseAmount(raw)
    }

    private fun extractRefId(normalized: String): String? {
        val candidates = refRegex.findAll(normalized)
            .map {
                it.groupValues[1]
                    .trim()
                    .trimEnd('.')
                    .replace(trailingOperatorTagRegex, "")
            }
            .filter { it.isNotEmpty() }
            .toList()
        if (candidates.isEmpty()) return null
        return candidates.lastOrNull { token -> token.any { it.isDigit() } }
    }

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

        val extractedRef = extractRefId(normalized)
        val bonusMatch = bonusOrCommissionRegex.find(normalized)
        val hasBonusOrCommission = bonusMatch != null
        val bonusI = extractMatchedAmount(bonusMatch) ?: 0L
        val solde = extractMatchedAmount(soldeRegex.find(normalized)) ?: 0L
        val fraisMatch = fraisRegex.find(normalized)
        val hasFraisInSms = fraisMatch != null
        val fraisJ = extractMatchedAmount(fraisMatch) ?: 0L
        val raison = raisonRegex.find(normalized)?.groupValues?.get(1)?.trim()

        // 1. MVola Dépôt
        mvolaDepotRegex.find(normalized)?.let { match ->
            val refId = extractedRef?.takeIf { it.isNotEmpty() } ?: return null
            val name = match.groupValues[1].trim()
            val phone = match.groupValues[2].trim()
            val amountH = parseAmount(match.groupValues[3]) ?: return null
            val (dateText, timeText, timestamp) = sanitizeDateTime(
                match.groupValues[4],
                match.groupValues[5],
                fallbackTimestampMillis
            )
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

        // 2. MVola Retrait vs MVola Transfert Miditra ("... Ar recu de ...")
        mvolaRecuRegex.find(normalized)?.let { match ->
            val refId = extractedRef?.takeIf { it.isNotEmpty() } ?: return null
            val amountH = parseAmount(match.groupValues[1]) ?: return null
            val rawName = match.groupValues[2].trim()
            val phone = match.groupValues[3].trim()
            val (dateText, timeText, timestamp) = sanitizeDateTime(
                match.groupValues[4],
                match.groupValues[5],
                fallbackTimestampMillis
            )
            val txType = if (hasBonusOrCommission) {
                TransactionType.RETRAIT
            } else {
                TransactionType.TRANSFERT_MIDITRA
            }
            val displayName = rawName.ifEmpty {
                if (txType == TransactionType.RETRAIT) "Retrait MVola" else "Afindra MVola"
            }
            return ParsedSms(
                operator = OperatorType.MVOLA,
                type = txType,
                refId = refId,
                solde = solde,
                name = displayName,
                phoneNumber = phone,
                dateText = dateText,
                timeText = timeText,
                timestampMillis = timestamp,
                amountH = amountH,
                bonusI = if (txType == TransactionType.RETRAIT) bonusI else 0L,
                fraisJ = 0L,
                needsValidation = false,
                rawSms = trimmed
            )
        }

        // 3. MVola Transfert Mivoaka ("5 000 Ar envoye a TSIORY 0387661205 le ...")
        mvolaTransfertEnvoiRegex.find(normalized)?.let { match ->
            val refId = extractedRef?.takeIf { it.isNotEmpty() } ?: return null
            val amountH = parseAmount(match.groupValues[1]) ?: return null
            val rawName = match.groupValues[2].trim()
            val phone = match.groupValues[3].trim()
            val (dateText, timeText, timestamp) = sanitizeDateTime(
                match.groupValues[4],
                match.groupValues[5],
                fallbackTimestampMillis
            )
            return ParsedSms(
                operator = OperatorType.MVOLA,
                type = TransactionType.TRANSFERT_MIVOAKA,
                refId = refId,
                solde = solde,
                name = rawName.ifEmpty { "Afindra MVola" },
                phoneNumber = phone,
                dateText = dateText,
                timeText = timeText,
                timestampMillis = timestamp,
                amountH = amountH,
                bonusI = 0L,
                fraisJ = fraisJ,
                needsValidation = (fraisJ == 0L),
                rawSms = trimmed
            )
        }

        // 4. MVola Facture ("7 015 Ar envoye a JIRAMA le ...")
        mvolaFactureRegex.find(normalized)?.let { match ->
            val refId = extractedRef?.takeIf { it.isNotEmpty() } ?: return null
            val amountH = parseAmount(match.groupValues[1]) ?: return null
            val biller = match.groupValues[2].trim()
            val (dateText, timeText, timestamp) = sanitizeDateTime(
                match.groupValues[3],
                match.groupValues[4],
                fallbackTimestampMillis
            )
            val displayName = if (!raison.isNullOrBlank()) "$biller • $raison" else biller
            return ParsedSms(
                operator = OperatorType.MVOLA,
                type = TransactionType.FACTURE,
                refId = refId,
                solde = solde,
                name = displayName,
                phoneNumber = biller,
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

        // 5. MVola Fahana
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

        // 6. Orange Money Dépôt (needs validation because Frais J is not in SMS)
        orangeDepotRegex.find(normalized)?.let { match ->
            val refId = extractedRef?.takeIf { it.isNotEmpty() } ?: return null
            val amountRaw = match.groupValues[1].ifBlank { match.groupValues[2] }
            val amountH = parseAmount(amountRaw) ?: return null
            val rawName = match.groupValues[3].trim()
            val phone = normalizeOrangePhone(match.groupValues[4].trim())
            val (dateText, timeText, timestamp) = resolveDateTime(normalized, refId, fallbackTimestampMillis)
            return ParsedSms(
                operator = OperatorType.ORANGE_MONEY,
                type = TransactionType.DEPOT,
                refId = refId,
                solde = solde,
                name = rawName.ifEmpty { "Dépôt Orange" },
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

        // 6b. Orange Money Dépôt ("Depot de 1000 Ar pour NOM (032...) reussi...")
        orangeDepotPourRegex.find(normalized)?.let { match ->
            val refId = extractedRef?.takeIf { it.isNotEmpty() } ?: return null
            val amountH = parseAmount(match.groupValues[1]) ?: return null
            val rawName = match.groupValues[2].trim()
            val phone = normalizeOrangePhone(match.groupValues[3].trim())
            val (dateText, timeText, timestamp) = resolveDateTime(normalized, refId, fallbackTimestampMillis)
            return ParsedSms(
                operator = OperatorType.ORANGE_MONEY,
                type = TransactionType.DEPOT,
                refId = refId,
                solde = solde,
                name = rawName.ifEmpty { "Dépôt Orange" },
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

        // 6c. Orange Money Dépôt alt ("Depot de 032... reussi. Montant: ... Ar")
        orangeDepotAltRegex.find(normalized)?.let { match ->
            val refId = extractedRef?.takeIf { it.isNotEmpty() } ?: return null
            val phone = normalizeOrangePhone(match.groupValues[1].trim())
            val amountRaw = match.groupValues[2].ifBlank { match.groupValues[3] }
            val amountH = parseAmount(amountRaw) ?: return null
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

        // 7. Orange Money Retrait
        orangeRetraitRegex.find(normalized)?.let { match ->
            val refId = extractedRef?.takeIf { it.isNotEmpty() } ?: return null
            val phone = normalizeOrangePhone(match.groupValues[1].trim())
            val amountRaw = match.groupValues[2].ifBlank { match.groupValues[3] }
            val amountH = parseAmount(amountRaw) ?: return null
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

        // 8. Orange Money Fahana (Tombony I = 4% of amountH when not present in SMS)
        orangeFahanaRegex.find(normalized)?.let { match ->
            val refId = extractedRef?.takeIf { it.isNotEmpty() } ?: return null
            val telco = match.groupValues[1].trim()
            val amountRaw = match.groupValues[2].ifBlank { match.groupValues[3] }
            val amountH = parseAmount(amountRaw) ?: return null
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

        // 9. Orange Money Facture (e.g. Paiement JIRAMA)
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
                fraisJ = fraisJ,
                needsValidation = false,
                rawSms = trimmed
            )
        }

        // 10. Orange Money Transfert Mivoaka ("Votre transfert de ... Ar vers ... est reussi")
        orangeTransfertEnvoiRegex.find(normalized)?.let { match ->
            val refId = extractedRef?.takeIf { it.isNotEmpty() } ?: return null
            val amountRaw = match.groupValues[1].ifBlank { match.groupValues[2] }
            val amountH = parseAmount(amountRaw) ?: return null
            val phone = normalizeOrangePhone(match.groupValues[3].trim())
            val (dateText, timeText, timestamp) = resolveDateTime(normalized, refId, fallbackTimestampMillis)
            return ParsedSms(
                operator = OperatorType.ORANGE_MONEY,
                type = TransactionType.TRANSFERT_MIVOAKA,
                refId = refId,
                solde = solde,
                name = "Afindra Orange",
                phoneNumber = phone,
                dateText = dateText,
                timeText = timeText,
                timestampMillis = timestamp,
                amountH = amountH,
                bonusI = 0L,
                fraisJ = fraisJ,
                needsValidation = (fraisJ == 0L),
                rawSms = trimmed
            )
        }

        // 11. Orange Money Transfert Miditra ("Vous avez recu un transfert de ... Ar venant du ...")
        orangeTransfertRecuRegex.find(normalized)?.let { match ->
            val refId = extractedRef?.takeIf { it.isNotEmpty() } ?: return null
            val amountRaw = match.groupValues[1].ifBlank { match.groupValues[2] }
            val amountH = parseAmount(amountRaw) ?: return null
            val phone = normalizeOrangePhone(match.groupValues[3].trim())
            val (dateText, timeText, timestamp) = resolveDateTime(normalized, refId, fallbackTimestampMillis)
            return ParsedSms(
                operator = OperatorType.ORANGE_MONEY,
                type = TransactionType.TRANSFERT_MIDITRA,
                refId = refId,
                solde = solde,
                name = "Afindra Orange",
                phoneNumber = phone,
                dateText = dateText,
                timeText = timeText,
                timestampMillis = timestamp,
                amountH = amountH,
                bonusI = 0L,
                fraisJ = 0L,
                needsValidation = false,
                rawSms = trimmed
            )
        }

        // 12. Airtel Money Dépôt (needs validation because Frais J is not in SMS)
        airtelDepotRegex.find(normalized)?.let { match ->
            val refId = extractedRef?.takeIf { it.isNotEmpty() } ?: return null
            val amountH = parseAmount(match.groupValues[1]) ?: return null
            val name = match.groupValues[2].trim().ifEmpty { "Dépôt Airtel" }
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

        // 13. Airtel Money Fahana (Recharge)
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

        // 14. Airtel Money Retrait ("Vous avez recu ... Ar de *37868727 avec commission ...")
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

        // 15. Airtel Money Transfert Mivoaka ("Vous avez transfere Ar 1008800 au 353255051 ...")
        airtelTransfertEnvoiRegex.find(normalized)?.let { match ->
            val refId = extractedRef?.takeIf { it.isNotEmpty() } ?: return null
            val amountRaw = match.groupValues[1].ifBlank { match.groupValues[2] }
            val amountH = parseAmount(amountRaw) ?: return null
            val phone = normalizeAirtelPhone(match.groupValues[3].trim())
            val (dateText, timeText, timestamp) = resolveDateTime(normalized, refId, fallbackTimestampMillis)
            return ParsedSms(
                operator = OperatorType.AIRTEL_MONEY,
                type = TransactionType.TRANSFERT_MIVOAKA,
                refId = refId,
                solde = solde,
                name = "Afindra Airtel",
                phoneNumber = phone,
                dateText = dateText,
                timeText = timeText,
                timestampMillis = timestamp,
                amountH = amountH,
                bonusI = 0L,
                fraisJ = fraisJ,
                needsValidation = (fraisJ == 0L),
                rawSms = trimmed
            )
        }

        // 16. Airtel Money Transfert Miditra ("Vous avez recu Ar 15000 du 331630850 ...")
        airtelTransfertRecuRegex.find(normalized)?.let { match ->
            val refId = extractedRef?.takeIf { it.isNotEmpty() } ?: return null
            val amountRaw = match.groupValues[1].ifBlank { match.groupValues[2] }
            val amountH = parseAmount(amountRaw) ?: return null
            val phone = normalizeAirtelPhone(match.groupValues[3].trim())
            val (dateText, timeText, timestamp) = resolveDateTime(normalized, refId, fallbackTimestampMillis)
            return ParsedSms(
                operator = OperatorType.AIRTEL_MONEY,
                type = TransactionType.TRANSFERT_MIDITRA,
                refId = refId,
                solde = solde,
                name = "Afindra Airtel",
                phoneNumber = phone,
                dateText = dateText,
                timeText = timeText,
                timestampMillis = timestamp,
                amountH = amountH,
                bonusI = 0L,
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

        if (starts.size < 2) {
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
            return sanitizeDateTime(match.groupValues[1], match.groupValues[2], fallbackMillis)
        }

        transIdDateTimeRegex.find(refId)?.let { match ->
            val yy = match.groupValues[1]
            val mm = match.groupValues[2]
            val dd = match.groupValues[3]
            val hh = match.groupValues[4]
            val min = match.groupValues[5]
            val dateText = "$dd/$mm/$yy"
            val timeText = "$hh:$min"
            val millis = parseDateTimeToMillis(dateText, timeText, Long.MIN_VALUE)
            val twoDaysMs = 2L * 86_400_000L
            val fiveYearsMs = 5L * 365L * 86_400_000L
            if (millis != Long.MIN_VALUE && millis <= fallbackMillis + twoDaysMs && millis >= fallbackMillis - fiveYearsMs) {
                return Triple(dateText, timeText, millis)
            }
        }

        return Triple(formatDate(fallbackMillis), formatTime(fallbackMillis), fallbackMillis)
    }

    internal fun sanitizeDateTime(
        dateText: String,
        timeText: String,
        fallbackMillis: Long
    ): Triple<String, String, Long> {
        val cleanDate = dateText.trim().replace('-', '/')
        val cleanTime = timeText.trim().replace('h', ':').replace('H', ':')
        val parsedMillis = parseDateTimeToMillis(cleanDate, cleanTime, Long.MIN_VALUE)
        if (parsedMillis == Long.MIN_VALUE) {
            return Triple(formatDate(fallbackMillis), formatTime(fallbackMillis), fallbackMillis)
        }
        val twoDaysMs = 2L * 86_400_000L
        if (parsedMillis <= fallbackMillis + twoDaysMs) {
            return Triple(cleanDate, cleanTime, parsedMillis)
        }
        val cal = Calendar.getInstance(Locale.FRANCE).apply {
            timeInMillis = parsedMillis
            add(Calendar.YEAR, -1)
        }
        val shiftedMillis = cal.timeInMillis
        return if (shiftedMillis <= fallbackMillis + twoDaysMs) {
            Triple(formatDate(shiftedMillis), formatTime(shiftedMillis), shiftedMillis)
        } else {
            Triple(formatDate(fallbackMillis), formatTime(fallbackMillis), fallbackMillis)
        }
    }

    internal fun normalizeOrangePhone(raw: String): String {
        val cleaned = raw.trim()
        return when {
            cleaned.startsWith("+261") -> "0" + cleaned.removePrefix("+261")
            cleaned.startsWith("261") && cleaned.length == 12 -> "0" + cleaned.removePrefix("261")
            cleaned.length == 9 && cleaned.startsWith("3") -> "0$cleaned"
            else -> cleaned
        }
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
        val cleanDate = dateText.trim().replace('-', '/')
        val cleanTime = timeText.trim().replace('h', ':').replace('H', ':')
        val parts = cleanDate.split('/')
        val yearPartLen = parts.getOrNull(2)?.length ?: 2
        val datePattern = if (yearPartLen >= 4) "d/M/yyyy" else "d/M/yy"
        val combined = "$cleanDate $cleanTime"
        return try {
            val sdf = SimpleDateFormat("$datePattern H:mm", Locale.FRANCE).apply {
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
