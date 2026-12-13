package com.example.data.export

import com.example.data.local.MvolaTransactionEntity

object CsvExporter {
    private const val UTF8_BOM = "\uFEFF"

    private val headers = listOf(
        "Mpandraharaha",
        "Karazana",
        "ID (Ref)",
        "Ambimbola (Solde)",
        "Anarana",
        "Laharana",
        "Daty",
        "Ora",
        "Vola (H)",
        "Bonus (I)",
        "Vola miala (J)",
        "Mandefa sy maka (K)",
        "Vidiny maka (L)",
        "Tombony (M)",
        "Fanamarinana"
    )

    fun toCsvString(transactions: List<MvolaTransactionEntity>): String {
        val sb = StringBuilder()
        sb.append(UTF8_BOM)
        sb.appendLine(headers.joinToString(",") { escapeCsv(it) })
        for (tx in transactions) {
            val row = listOf(
                tx.operator.label,
                tx.type.label,
                tx.refId,
                tx.solde.toString(),
                tx.name,
                tx.phoneNumber,
                tx.dateText,
                tx.timeText,
                tx.amountH.toString(),
                tx.bonusI.toString(),
                tx.fraisJ.toString(),
                tx.mandefaSyMakaK.toString(),
                tx.vidinyMakaL.toString(),
                tx.tombonyM.toString(),
                if (tx.needsValidation) "Mila fanamarinana" else "Voamarina"
            )
            sb.appendLine(row.joinToString(",") { escapeCsv(it) })
        }
        return sb.toString()
    }

    private fun escapeCsv(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        return if (needsQuotes) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }
}
