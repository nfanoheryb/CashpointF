package com.example.data.repository

import com.example.data.backup.BackupCodec
import com.example.data.local.DefaultFactureBrackets
import com.example.data.local.DefaultFeeBrackets
import com.example.data.local.FactureBracketEntity
import com.example.data.local.FeeBracketEntity
import com.example.data.local.MvolaDao
import com.example.data.local.MvolaTransactionEntity
import com.example.data.local.TransactionType
import com.example.data.parser.MvolaSmsParser
import com.example.data.parser.ParsedSms
import com.example.data.parser.ProfitCalculator
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class ImportSummary(
    val parsedCount: Int,
    val insertedCount: Int,
    val duplicateCount: Int
)

data class RestoreSummary(
    val success: Boolean,
    val insertedTransactions: Int,
    val skippedDuplicates: Int,
    val restoredBrackets: Int
)

class CashPointRepository(
    private val dao: MvolaDao,
    private val parseDispatcher: CoroutineDispatcher = Dispatchers.Default
) {

    private val bracketsSeedMutex = Mutex()

    val allTransactions: Flow<List<MvolaTransactionEntity>> = dao.observeAllTransactions()
    val feeBrackets: Flow<List<FeeBracketEntity>> = dao.observeFeeBrackets()
    val factureBrackets: Flow<List<FactureBracketEntity>> = dao.observeFactureBrackets()

    suspend fun ensureDefaultFeeBrackets() {
        bracketsSeedMutex.withLock {
            if (dao.countFeeBrackets() == 0) {
                dao.insertFeeBrackets(DefaultFeeBrackets.ALL)
            } else {
                val existingFee = dao.getFeeBracketsOnce()
                val seenFee = HashSet<String>()
                for (item in existingFee) {
                    val key = "${item.minAmount}:${item.maxAmount}:${item.mandefaSyMakaK}:${item.vidinyMakaL}"
                    if (!seenFee.add(key)) {
                        dao.deleteFeeBracketById(item.id)
                    }
                }
            }
            if (dao.countFactureBrackets() == 0) {
                dao.insertFactureBrackets(DefaultFactureBrackets.ALL)
            } else {
                val existingFacture = dao.getFactureBracketsOnce()
                val seenFacture = HashSet<String>()
                for (item in existingFacture) {
                    val key = "${item.minAmount}:${item.maxAmount}:${item.bonusI}:${item.vidinyMandefaJ}:${item.saranyK}"
                    if (!seenFacture.add(key)) {
                        dao.deleteFactureBracketById(item.id)
                    }
                }
            }
        }
    }

    suspend fun ingestSingleSms(
        rawSms: String,
        fallbackTimestampMillis: Long = System.currentTimeMillis()
    ): Boolean {
        ensureDefaultFeeBrackets()
        val parsed = withContext(parseDispatcher) {
            MvolaSmsParser.parseSingle(rawSms, fallbackTimestampMillis)
        } ?: return false
        val brackets = dao.getFeeBracketsOnce()
        val factureTable = dao.getFactureBracketsOnce()
        val entity = ProfitCalculator.calculate(parsed, brackets, factureTable)
        return dao.insertTransaction(entity) != -1L
    }

    suspend fun saveManualTransaction(
        parsed: ParsedSms,
        manualOverride: Boolean = false
    ): Boolean {
        ensureDefaultFeeBrackets()
        val brackets = dao.getFeeBracketsOnce()
        val factureTable = dao.getFactureBracketsOnce()
        val entity = ProfitCalculator.calculate(parsed, brackets, factureTable)
            .copy(manualOverride = manualOverride)
        return dao.insertTransaction(entity) != -1L
    }

    suspend fun ingestPastedText(
        rawText: String,
        fallbackTimestampMillis: Long = System.currentTimeMillis()
    ): ImportSummary {
        ensureDefaultFeeBrackets()
        val parsedList = withContext(parseDispatcher) {
            MvolaSmsParser.parseBatch(rawText, fallbackTimestampMillis)
        }
        return insertParsedList(parsedList)
    }

    suspend fun ingestSmsMessages(messages: List<Pair<String, Long>>): ImportSummary {
        ensureDefaultFeeBrackets()
        val parsedList = withContext(parseDispatcher) {
            messages.flatMap { (body, timestamp) ->
                MvolaSmsParser.parseBatch(body, timestamp)
            }
        }
        return insertParsedList(parsedList)
    }

    private suspend fun insertParsedList(parsedList: List<ParsedSms>): ImportSummary {
        if (parsedList.isEmpty()) {
            return ImportSummary(parsedCount = 0, insertedCount = 0, duplicateCount = 0)
        }
        val brackets = dao.getFeeBracketsOnce()
        val factureTable = dao.getFactureBracketsOnce()
        val entities = parsedList.map { ProfitCalculator.calculate(it, brackets, factureTable) }
        val rowIds = dao.insertTransactions(entities)
        val inserted = rowIds.count { it != -1L }
        val duplicates = rowIds.size - inserted
        return ImportSummary(
            parsedCount = parsedList.size,
            insertedCount = inserted,
            duplicateCount = duplicates
        )
    }

    suspend fun validateDepotTransaction(transaction: MvolaTransactionEntity, fraisJ: Long) {
        ensureDefaultFeeBrackets()
        val brackets = dao.getFeeBracketsOnce()
        val validated = ProfitCalculator.validateDepot(transaction, fraisJ, brackets)
        dao.updateTransaction(validated)
    }

    suspend fun updateFactureTransaction(
        transaction: MvolaTransactionEntity,
        bonusI: Long,
        fraisJ: Long,
        saranyK: Long = transaction.mandefaSyMakaK
    ) {
        val updated = ProfitCalculator.updateFacture(transaction, bonusI, fraisJ, saranyK)
        dao.updateTransaction(updated)
    }

    suspend fun deleteTransaction(id: Long) {
        dao.deleteTransactionById(id)
    }

    suspend fun saveFeeBracket(bracket: FeeBracketEntity) {
        if (bracket.id == 0L) {
            dao.insertFeeBracket(bracket)
        } else {
            dao.updateFeeBracket(bracket)
        }
    }

    suspend fun deleteFeeBracket(id: Long) {
        dao.deleteFeeBracketById(id)
    }

    suspend fun resetFeeBracketsToDefault() {
        dao.deleteAllFeeBrackets()
        dao.insertFeeBrackets(DefaultFeeBrackets.ALL)
    }

    suspend fun recalculateAllDepotProfits(): Int {
        val brackets = dao.getFeeBracketsOnce()
        val depots = dao.getTransactionsByTypeOnce(TransactionType.DEPOT)
        val transfers = dao.getTransactionsByTypeOnce(TransactionType.TRANSFERT_MIVOAKA)
        val targets = depots + transfers
        if (targets.isEmpty()) return 0
        val updated = targets.map { ProfitCalculator.recalculateDepot(it, brackets) }
        dao.updateTransactions(updated)
        return updated.size
    }

    suspend fun repairFutureDatedTransactions(nowMillis: Long = System.currentTimeMillis()): Int {
        val twoDaysMs = 2L * 86_400_000L
        val futureRows = dao.getTransactionsAfterOnce(nowMillis + twoDaysMs)
        if (futureRows.isEmpty()) return 0
        val fixed = futureRows.map { tx ->
            val refMillis = tx.createdAtMillis.takeIf { it in 1L..nowMillis } ?: nowMillis
            val (fixedDate, fixedTime, fixedMillis) = MvolaSmsParser.sanitizeDateTime(
                tx.dateText,
                tx.timeText,
                refMillis
            )
            tx.copy(
                dateText = fixedDate,
                timeText = fixedTime,
                timestampMillis = fixedMillis
            )
        }
        dao.updateTransactions(fixed)
        return fixed.size
    }

    suspend fun saveFactureBracket(bracket: FactureBracketEntity) {
        if (bracket.id == 0L) {
            dao.insertFactureBracket(bracket)
        } else {
            dao.updateFactureBracket(bracket)
        }
    }

    suspend fun deleteFactureBracket(id: Long) {
        dao.deleteFactureBracketById(id)
    }

    suspend fun resetFactureBracketsToDefault() {
        dao.deleteAllFactureBrackets()
        dao.insertFactureBrackets(DefaultFactureBrackets.ALL)
    }

    suspend fun setAllFactureBracketsFraisJ(fraisJ: Long) {
        ensureDefaultFeeBrackets()
        val safeFrais = fraisJ.coerceAtLeast(0L)
        val existing = dao.getFactureBracketsOnce()
        if (existing.isEmpty()) return
        val updated = existing.map { it.copy(vidinyMandefaJ = safeFrais) }
        dao.insertFactureBrackets(updated)
    }

    suspend fun setAllFactureBracketsSaranyK(saranyK: Long) {
        ensureDefaultFeeBrackets()
        val safeK = saranyK.coerceAtLeast(0L)
        val existing = dao.getFactureBracketsOnce()
        if (existing.isEmpty()) return
        val updated = existing.map { it.copy(saranyK = safeK) }
        dao.insertFactureBrackets(updated)
    }

    suspend fun recalculateAllFactureProfits(): Int {
        val factureTable = dao.getFactureBracketsOnce()
        val factures = dao.getTransactionsByTypeOnce(TransactionType.FACTURE)
        if (factures.isEmpty()) return 0
        val updated = factures.map { ProfitCalculator.recalculateFacture(it, factureTable) }
        dao.updateTransactions(updated)
        return updated.size
    }

    suspend fun exportBackupJson(): String {
        ensureDefaultFeeBrackets()
        val transactions = dao.getAllTransactionsOnce()
        val brackets = dao.getFeeBracketsOnce()
        val factureTable = dao.getFactureBracketsOnce()
        return BackupCodec.encode(transactions, brackets, factureTable)
    }

    suspend fun importBackupJson(jsonText: String): RestoreSummary {
        val payload = BackupCodec.decode(jsonText)
            ?: return RestoreSummary(success = false, insertedTransactions = 0, skippedDuplicates = 0, restoredBrackets = 0)

        var restoredBrackets = 0
        if (payload.feeBrackets.isNotEmpty()) {
            dao.deleteAllFeeBrackets()
            dao.insertFeeBrackets(payload.feeBrackets)
            restoredBrackets += payload.feeBrackets.size
        }
        if (payload.factureBrackets.isNotEmpty()) {
            dao.deleteAllFactureBrackets()
            dao.insertFactureBrackets(payload.factureBrackets)
            restoredBrackets += payload.factureBrackets.size
        }

        val rowIds = if (payload.transactions.isNotEmpty()) {
            dao.insertTransactions(payload.transactions)
        } else {
            emptyList()
        }
        val inserted = rowIds.count { it != -1L }
        val duplicates = rowIds.size - inserted
        return RestoreSummary(
            success = true,
            insertedTransactions = inserted,
            skippedDuplicates = duplicates,
            restoredBrackets = restoredBrackets
        )
    }
}
