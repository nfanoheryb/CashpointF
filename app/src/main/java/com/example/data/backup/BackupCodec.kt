package com.example.data.backup

import com.example.data.local.FactureBracketEntity
import com.example.data.local.FeeBracketEntity
import com.example.data.local.MvolaTransactionEntity
import com.example.data.local.OperatorType
import com.example.data.local.TransactionType
import org.json.JSONArray
import org.json.JSONObject

data class BackupPayload(
    val transactions: List<MvolaTransactionEntity>,
    val feeBrackets: List<FeeBracketEntity>,
    val factureBrackets: List<FactureBracketEntity> = emptyList()
)

object BackupCodec {

    private const val BACKUP_FORMAT_VERSION = 4

    fun encode(
        transactions: List<MvolaTransactionEntity>,
        feeBrackets: List<FeeBracketEntity>,
        factureBrackets: List<FactureBracketEntity> = emptyList()
    ): String {
        val root = JSONObject()
        root.put("version", BACKUP_FORMAT_VERSION)
        root.put("app", "Cash Point F")
        root.put("exportedAtMillis", System.currentTimeMillis())

        val bracketsArray = JSONArray()
        for (bracket in feeBrackets) {
            val obj = JSONObject()
            obj.put("minAmount", bracket.minAmount)
            obj.put("maxAmount", bracket.maxAmount)
            obj.put("mandefaSyMakaK", bracket.mandefaSyMakaK)
            obj.put("vidinyMakaL", bracket.vidinyMakaL)
            bracketsArray.put(obj)
        }
        root.put("feeBrackets", bracketsArray)

        val factureArray = JSONArray()
        for (bracket in factureBrackets) {
            val obj = JSONObject()
            obj.put("minAmount", bracket.minAmount)
            obj.put("maxAmount", bracket.maxAmount)
            obj.put("bonusI", bracket.bonusI)
            obj.put("vidinyMandefaJ", bracket.vidinyMandefaJ)
            obj.put("saranyK", bracket.saranyK)
            factureArray.put(obj)
        }
        root.put("factureBrackets", factureArray)

        val txArray = JSONArray()
        for (tx in transactions) {
            val obj = JSONObject()
            obj.put("operator", tx.operator.name)
            obj.put("type", tx.type.name)
            obj.put("refId", tx.refId)
            obj.put("solde", tx.solde)
            obj.put("name", tx.name)
            obj.put("phoneNumber", tx.phoneNumber)
            obj.put("dateText", tx.dateText)
            obj.put("timeText", tx.timeText)
            obj.put("timestampMillis", tx.timestampMillis)
            obj.put("amountH", tx.amountH)
            obj.put("bonusI", tx.bonusI)
            obj.put("fraisJ", tx.fraisJ)
            obj.put("mandefaSyMakaK", tx.mandefaSyMakaK)
            obj.put("vidinyMakaL", tx.vidinyMakaL)
            obj.put("tombonyM", tx.tombonyM)
            obj.put("needsValidation", tx.needsValidation)
            obj.put("manualOverride", tx.manualOverride)
            obj.put("rawSms", tx.rawSms)
            obj.put("createdAtMillis", tx.createdAtMillis)
            txArray.put(obj)
        }
        root.put("transactions", txArray)

        return root.toString(2)
    }

    fun decode(jsonText: String): BackupPayload? {
        return try {
            val root = JSONObject(jsonText)
            val txArray = root.optJSONArray("transactions") ?: return null
            val transactions = mutableListOf<MvolaTransactionEntity>()

            for (i in 0 until txArray.length()) {
                val obj = txArray.getJSONObject(i)
                val operator = OperatorType.entries.firstOrNull {
                    it.name == obj.optString("operator", "MVOLA")
                } ?: OperatorType.MVOLA
                val type = TransactionType.entries.firstOrNull {
                    it.name == obj.optString("type", "DEPOT")
                } ?: TransactionType.DEPOT
                val refId = obj.optString("refId", "").trim()
                if (refId.isEmpty()) continue

                transactions.add(
                    MvolaTransactionEntity(
                        operator = operator,
                        type = type,
                        refId = refId,
                        solde = obj.optLong("solde", 0L),
                        name = obj.optString("name", ""),
                        phoneNumber = obj.optString("phoneNumber", ""),
                        dateText = obj.optString("dateText", ""),
                        timeText = obj.optString("timeText", ""),
                        timestampMillis = obj.optLong("timestampMillis", System.currentTimeMillis()),
                        amountH = obj.optLong("amountH", 0L),
                        bonusI = obj.optLong("bonusI", 0L),
                        fraisJ = obj.optLong("fraisJ", 0L),
                        mandefaSyMakaK = obj.optLong("mandefaSyMakaK", 0L),
                        vidinyMakaL = obj.optLong("vidinyMakaL", 0L),
                        tombonyM = obj.optLong("tombonyM", 0L),
                        needsValidation = obj.optBoolean("needsValidation", false),
                        manualOverride = obj.optBoolean("manualOverride", false),
                        rawSms = obj.optString("rawSms", ""),
                        createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                    )
                )
            }

            val bracketsArray = root.optJSONArray("feeBrackets")
            val brackets = mutableListOf<FeeBracketEntity>()
            if (bracketsArray != null) {
                for (i in 0 until bracketsArray.length()) {
                    val obj = bracketsArray.getJSONObject(i)
                    brackets.add(
                        FeeBracketEntity(
                            minAmount = obj.optLong("minAmount", 0L),
                            maxAmount = obj.optLong("maxAmount", 0L),
                            mandefaSyMakaK = obj.optLong("mandefaSyMakaK", 0L),
                            vidinyMakaL = obj.optLong("vidinyMakaL", 0L)
                        )
                    )
                }
            }

            val factureArray = root.optJSONArray("factureBrackets")
            val factureBrackets = mutableListOf<FactureBracketEntity>()
            if (factureArray != null) {
                for (i in 0 until factureArray.length()) {
                    val obj = factureArray.getJSONObject(i)
                    factureBrackets.add(
                        FactureBracketEntity(
                            minAmount = obj.optLong("minAmount", 0L),
                            maxAmount = obj.optLong("maxAmount", 0L),
                            bonusI = obj.optLong("bonusI", 0L),
                            vidinyMandefaJ = obj.optLong("vidinyMandefaJ", 500L),
                            saranyK = obj.optLong("saranyK", 600L)
                        )
                    )
                }
            }

            BackupPayload(
                transactions = transactions,
                feeBrackets = brackets,
                factureBrackets = factureBrackets
            )
        } catch (_: Exception) {
            null
        }
    }
}
