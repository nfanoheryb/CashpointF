package com.example.data.parser

import com.example.data.local.FeeBracketEntity
import com.example.data.local.MvolaTransactionEntity
import com.example.data.local.TransactionType

object ProfitCalculator {

    fun calculate(
        parsed: ParsedSms,
        brackets: List<FeeBracketEntity>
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

            TransactionType.RETRAIT,
            TransactionType.FACTURE -> {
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

            TransactionType.FAHANA -> {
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

    fun findBracket(
        amount: Long,
        brackets: List<FeeBracketEntity>
    ): FeeBracketEntity? {
        return brackets
            .sortedBy { it.minAmount }
            .firstOrNull { amount in it.minAmount..it.maxAmount }
    }
}
