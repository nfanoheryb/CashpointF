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
    val manualOverride: Boolean = false,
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

@Entity(tableName = "facture_brackets")
data class FactureBracketEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val minAmount: Long,
    val maxAmount: Long,
    val bonusI: Long,
    val vidinyMandefaJ: Long = 500L,
    val saranyK: Long = 600L
)

object DefaultFactureBrackets {
    val ALL: List<FactureBracketEntity> = listOf(
        FactureBracketEntity(minAmount = 100L, maxAmount = 1_000L, bonusI = 10L, vidinyMandefaJ = 500L, saranyK = 600L),
        FactureBracketEntity(minAmount = 1_000L, maxAmount = 5_150L, bonusI = 67L, vidinyMandefaJ = 500L, saranyK = 600L),
        FactureBracketEntity(minAmount = 5_200L, maxAmount = 10_300L, bonusI = 142L, vidinyMandefaJ = 500L, saranyK = 600L),
        FactureBracketEntity(minAmount = 10_400L, maxAmount = 20_600L, bonusI = 208L, vidinyMandefaJ = 500L, saranyK = 600L),
        FactureBracketEntity(minAmount = 20_700L, maxAmount = 25_000L, bonusI = 208L, vidinyMandefaJ = 500L, saranyK = 600L),
        FactureBracketEntity(minAmount = 25_001L, maxAmount = 50_000L, bonusI = 292L, vidinyMandefaJ = 500L, saranyK = 600L),
        FactureBracketEntity(minAmount = 50_001L, maxAmount = 100_000L, bonusI = 333L, vidinyMandefaJ = 500L, saranyK = 600L),
        FactureBracketEntity(minAmount = 101_900L, maxAmount = 250_000L, bonusI = 667L, vidinyMandefaJ = 500L, saranyK = 600L),
        FactureBracketEntity(minAmount = 250_000L, maxAmount = 505_000L, bonusI = 667L, vidinyMandefaJ = 500L, saranyK = 600L),
        FactureBracketEntity(minAmount = 506_000L, maxAmount = 1_009_000L, bonusI = 913L, vidinyMandefaJ = 500L, saranyK = 600L),
        FactureBracketEntity(minAmount = 1_009_500L, maxAmount = 2_014_700L, bonusI = 1_458L, vidinyMandefaJ = 500L, saranyK = 600L)
    )
}
