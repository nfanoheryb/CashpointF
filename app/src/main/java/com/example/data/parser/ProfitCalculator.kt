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
                val bracket = findBracket(parsed.amountH, brackets)
                val k = bracket?.mandefaSyMakaK ?: 0L
                val l = bracket?.vidinyMakaL ?: 0L
                val tombonyM = k - l - parsed.fraisJ + parsed.bonusI
                MvolaTransactionEntity(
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
                    rawSms = parsed.rawSms
                )
            }

            TransactionType.RETRAIT -> {
                MvolaTransactionEntity(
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
                    rawSms = parsed.rawSms
                )
            }

            TransactionType.FAHANA -> {
                val tombonyM = parsed.bonusI - parsed.fraisJ
                MvolaTransactionEntity(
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
                    rawSms = parsed.rawSms
                )
            }
        }
    }

    fun recalculateDepot(
        existing: MvolaTransactionEntity,
        brackets: List<FeeBracketEntity>
    ): MvolaTransactionEntity {
        if (existing.type != TransactionType.DEPOT) return existing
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
