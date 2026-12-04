package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "mvola_transactions",
    indices = [Index(value = ["refId"], unique = true)]
)
data class MvolaTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val operator: OperatorType = OperatorType.MVOLA,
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
    val mandefaSyMakaK: Long,
    val vidinyMakaL: Long,
    val tombonyM: Long,
    val needsValidation: Boolean = false,
    val rawSms: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "fee_brackets")
data class FeeBracketEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val minAmount: Long,
    val maxAmount: Long,
    val mandefaSyMakaK: Long,
    val vidinyMakaL: Long
)

object DefaultFeeBrackets {
    val ALL: List<FeeBracketEntity> = listOf(
        FeeBracketEntity(minAmount = 100L, maxAmount = 5_150L, mandefaSyMakaK = 500L, vidinyMakaL = 150L),
        FeeBracketEntity(minAmount = 5_151L, maxAmount = 10_300L, mandefaSyMakaK = 800L, vidinyMakaL = 275L),
        FeeBracketEntity(minAmount = 10_301L, maxAmount = 20_600L, mandefaSyMakaK = 1_500L, vidinyMakaL = 550L),
        FeeBracketEntity(minAmount = 20_601L, maxAmount = 25_000L, mandefaSyMakaK = 1_700L, vidinyMakaL = 650L),
        FeeBracketEntity(minAmount = 25_001L, maxAmount = 50_000L, mandefaSyMakaK = 2_600L, vidinyMakaL = 1_300L),
        FeeBracketEntity(minAmount = 50_001L, maxAmount = 100_000L, mandefaSyMakaK = 3_400L, vidinyMakaL = 1_900L),
        FeeBracketEntity(minAmount = 100_001L, maxAmount = 250_000L, mandefaSyMakaK = 5_800L, vidinyMakaL = 3_400L),
        FeeBracketEntity(minAmount = 250_001L, maxAmount = 505_000L, mandefaSyMakaK = 7_800L, vidinyMakaL = 4_700L),
        FeeBracketEntity(minAmount = 505_001L, maxAmount = 1_009_000L, mandefaSyMakaK = 13_000L, vidinyMakaL = 8_800L),
        FeeBracketEntity(minAmount = 1_009_001L, maxAmount = 2_014_700L, mandefaSyMakaK = 21_000L, vidinyMakaL = 14_700L),
        FeeBracketEntity(minAmount = 2_014_701L, maxAmount = 3_020_000L, mandefaSyMakaK = 31_000L, vidinyMakaL = 19_600L),
        FeeBracketEntity(minAmount = 3_020_001L, maxAmount = 4_002_500L, mandefaSyMakaK = 37_000L, vidinyMakaL = 24_500L),
        FeeBracketEntity(minAmount = 4_002_501L, maxAmount = 5_030_000L, mandefaSyMakaK = 45_000L, vidinyMakaL = 29_400L)
    )
}
