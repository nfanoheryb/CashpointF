package com.example.data.parser

import com.example.data.local.DefaultFactureBrackets
import com.example.data.local.FactureBracketEntity
import com.example.data.local.FeeBracketEntity
import com.example.data.local.MvolaTransactionEntity
import com.example.data.local.OperatorType
import com.example.data.local.TransactionType

object ProfitCalculator {

    fun calculate(
        parsed: ParsedSms,
        brackets: List<FeeBracketEntity>,
        factureBrackets: List<FactureBracketEntity> = DefaultFactureBrackets.ALL
    ): MvolaTransactionEntity {
        return when (parsed.type) {
            TransactionType.DEPOT -> {
                if (parsed.fraisJ > 0L) {
                    val bracket = findBracket(parsed.amountH, brackets)
                    val k = bracket?.mandefaSyMakaK ?: 0L
                    val l = bracket?.vidinyMakaL ?: 0L
                    val tombonyM = k - l - parsed.fraisJ + parsed.bonusI
                    MvolaTransactionEntity(
                        operator = parsed.operator,
                        type = parsed.type,
                        refId = parsed.refId,
                        solde = parsed.solde,
                        name = parsed.name,
                        phoneNumber = parsed.phoneNumber,
                        dateText = parsed.dateText,
                        timeText = parsed.timeText,
                        timestampMillis = parsed.timestampMillis,
                        amountH = parsed.amountH,
                        bonusI = parsed.bonusI,
                        fraisJ = parsed.fraisJ,
                        mandefaSyMakaK = k,
                        vidinyMakaL = l,
                        tombonyM = tombonyM,
                        needsValidation = parsed.needsValidation,
                        rawSms = parsed.rawSms
                    )
                } else {
                    // Raha tsisy J (J == 0), tsy miasa ny tabilao fa lay tombony operatera I no azo
                    MvolaTransactionEntity(
                        operator = parsed.operator,
                        type = parsed.type,
                        refId = parsed.refId,
                        solde = parsed.solde,
                        name = parsed.name,
                        phoneNumber = parsed.phoneNumber,
                        dateText = parsed.dateText,
                        timeText = parsed.timeText,
                        timestampMillis = parsed.timestampMillis,
                        amountH = parsed.amountH,
                        bonusI = parsed.bonusI,
                        fraisJ = 0L,
                        mandefaSyMakaK = 0L,
                        vidinyMakaL = 0L,
                        tombonyM = parsed.bonusI,
                        needsValidation = parsed.needsValidation,
                        rawSms = parsed.rawSms
                    )
                }
            }

            TransactionType.RETRAIT -> {
                MvolaTransactionEntity(
                    operator = parsed.operator,
                    type = parsed.type,
                    refId = parsed.refId,
                    solde = parsed.solde,
                    name = parsed.name,
                    phoneNumber = parsed.phoneNumber,
                    dateText = parsed.dateText,
                    timeText = parsed.timeText,
                    timestampMillis = parsed.timestampMillis,
                    amountH = parsed.amountH,
                    bonusI = parsed.bonusI,
                    fraisJ = 0L,
                    mandefaSyMakaK = 0L,
                    vidinyMakaL = 0L,
                    tombonyM = parsed.bonusI,
                    needsValidation = false,
                    rawSms = parsed.rawSms
                )
            }

            TransactionType.FACTURE -> {
                val bracket = if (parsed.operator == OperatorType.MVOLA) {
                    findFactureBracket(parsed.amountH, factureBrackets)
                } else {
                    null
                }
                val bonusI = when {
                    parsed.bonusI > 0L -> parsed.bonusI
                    bracket != null -> bracket.bonusI
                    else -> 0L
                }
                val fraisJ = when {
                    parsed.fraisJ > 0L -> parsed.fraisJ
                    bracket != null -> bracket.vidinyMandefaJ
                    else -> 500L
                }
                val tombonyM = bonusI + fraisJ
                MvolaTransactionEntity(
                    operator = parsed.operator,
                    type = parsed.type,
                    refId = parsed.refId,
                    solde = parsed.solde,
                    name = parsed.name,
                    phoneNumber = parsed.phoneNumber,
                    dateText = parsed.dateText,
                    timeText = parsed.timeText,
                    timestampMillis = parsed.timestampMillis,
                    amountH = parsed.amountH,
                    bonusI = bonusI,
                    fraisJ = fraisJ,
                    mandefaSyMakaK = 0L,
                    vidinyMakaL = 0L,
                    tombonyM = tombonyM,
                    needsValidation = false,
                    rawSms = parsed.rawSms
                )
            }

            TransactionType.FAHANA,
            TransactionType.TRANSFERT_MIDITRA,
            TransactionType.TRANSFERT_MIVOAKA -> {
                val tombonyM = parsed.bonusI - parsed.fraisJ
                MvolaTransactionEntity(
                    operator = parsed.operator,
                    type = parsed.type,
                    refId = parsed.refId,
                    solde = parsed.solde,
                    name = parsed.name,
                    phoneNumber = parsed.phoneNumber,
                    dateText = parsed.dateText,
                    timeText = parsed.timeText,
                    timestampMillis = parsed.timestampMillis,
                    amountH = parsed.amountH,
                    bonusI = parsed.bonusI,
                    fraisJ = parsed.fraisJ,
                    mandefaSyMakaK = 0L,
                    vidinyMakaL = 0L,
                    tombonyM = tombonyM,
                    needsValidation = false,
                    rawSms = parsed.rawSms
                )
            }
        }
    }

    fun validateDepot(
        existing: MvolaTransactionEntity,
        fraisJ: Long,
        brackets: List<FeeBracketEntity>
    ): MvolaTransactionEntity {
        val safeFrais = fraisJ.coerceAtLeast(0L)
        return if (safeFrais > 0L) {
            val bracket = findBracket(existing.amountH, brackets)
            val k = bracket?.mandefaSyMakaK ?: 0L
            val l = bracket?.vidinyMakaL ?: 0L
            val tombonyM = k - l - safeFrais + existing.bonusI
            existing.copy(
                fraisJ = safeFrais,
                mandefaSyMakaK = k,
                vidinyMakaL = l,
                tombonyM = tombonyM,
                needsValidation = false
            )
        } else {
            existing.copy(
                fraisJ = 0L,
                mandefaSyMakaK = 0L,
                vidinyMakaL = 0L,
                tombonyM = existing.bonusI,
                needsValidation = false
            )
        }
    }

    fun recalculateDepot(
        existing: MvolaTransactionEntity,
        brackets: List<FeeBracketEntity>
    ): MvolaTransactionEntity {
        if (existing.type != TransactionType.DEPOT) return existing
        if (existing.fraisJ <= 0L) {
            return existing.copy(
                mandefaSyMakaK = 0L,
                vidinyMakaL = 0L,
                tombonyM = existing.bonusI
            )
        }
        val bracket = findBracket(existing.amountH, brackets)
        val k = bracket?.mandefaSyMakaK ?: 0L
        val l = bracket?.vidinyMakaL ?: 0L
        val tombonyM = k - l - existing.fraisJ + existing.bonusI
        return existing.copy(
            mandefaSyMakaK = k,
            vidinyMakaL = l,
            tombonyM = tombonyM
        )
    }

    fun recalculateFacture(
        existing: MvolaTransactionEntity,
        factureBrackets: List<FactureBracketEntity>
    ): MvolaTransactionEntity {
        if (existing.type != TransactionType.FACTURE) return existing
        return if (existing.operator == OperatorType.MVOLA) {
            val bracket = findFactureBracket(existing.amountH, factureBrackets)
            val bonusI = bracket?.bonusI ?: existing.bonusI
            val fraisJ = bracket?.vidinyMandefaJ ?: if (existing.fraisJ > 0L) existing.fraisJ else 500L
            existing.copy(
                bonusI = bonusI,
                fraisJ = fraisJ,
                tombonyM = bonusI + fraisJ
            )
        } else {
            val fraisJ = if (existing.fraisJ > 0L) existing.fraisJ else 500L
            existing.copy(
                fraisJ = fraisJ,
                tombonyM = existing.bonusI + fraisJ
            )
        }
    }

    fun findBracket(
        amount: Long,
        brackets: List<FeeBracketEntity>
    ): FeeBracketEntity? {
        return brackets
            .sortedBy { it.minAmount }
            .firstOrNull { amount in it.minAmount..it.maxAmount }
    }

    fun findFactureBracket(
        amount: Long,
        brackets: List<FactureBracketEntity>
    ): FactureBracketEntity? {
        val sorted = brackets.sortedWith(compareBy<FactureBracketEntity> { it.minAmount }.thenBy { it.maxAmount })
        return sorted.firstOrNull { amount in it.minAmount..it.maxAmount }
            ?: sorted.firstOrNull { amount <= it.maxAmount }
            ?: sorted.lastOrNull()
    }
}
