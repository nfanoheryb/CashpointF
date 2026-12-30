package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.export.CsvExporter
import com.example.data.export.XlsxExporter
import com.example.data.local.FactureBracketEntity
import com.example.data.local.FeeBracketEntity
import com.example.data.local.MvolaTransactionEntity
import com.example.data.local.OperatorType
import com.example.data.local.TransactionType
import com.example.data.parser.MvolaSmsParser
import com.example.data.parser.ParsedSms
import com.example.data.parser.ProfitCalculator
import com.example.data.repository.CashPointRepository
import com.example.ui.model.Formatters
import com.example.ui.model.PeriodMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class OperatorFilter(val label: String) {
    ALL("Rehetra"),
    MVOLA("MVola"),
    ORANGE_MONEY("Orange"),
    AIRTEL_MONEY("Airtel"),
    CASH("Cash")
}

enum class TypeFilter(val label: String) {
    ALL("Rehetra"),
    AFINDRA("Afindra"),
    TRANSFERT_MIDITRA("Afindra Miditra"),
    TRANSFERT_MIVOAKA("Afindra Mivoaka"),
    DEPOT("Dépôt"),
    RETRAIT("Retrait"),
    FAHANA("Fahana"),
    FACTURE("Faktiora"),
    PENDING_VALIDATION("Mila fanamarinana")
}

enum class LedgerViewMode(val label: String) {
    TABLE("Tabilao"),
    CARDS("Karatra")
}

data class DashboardMetrics(
    val periodLabel: String = "",
    val totalDepot: Long = 0L,
    val depotCount: Int = 0,
    val totalRetrait: Long = 0L,
    val retraitCount: Int = 0,
    val totalFahana: Long = 0L,
    val fahanaCount: Int = 0,
    val totalFacture: Long = 0L,
    val factureCount: Int = 0,
    val totalTransfertMiditra: Long = 0L,
    val transfertMiditraCount: Int = 0,
    val totalTransfertMivoaka: Long = 0L,
    val transfertMivoakaCount: Int = 0,
    val volaMiditraTotal: Long = 0L,
    val volaMiditraCount: Int = 0,
    val volaMivoakaTotal: Long = 0L,
    val volaMivoakaCount: Int = 0,
    val totalProfit: Long = 0L,
    val totalBonus: Long = 0L,
    val totalFrais: Long = 0L,
    val latestSolde: Long? = null,
    val mvolaLatestSolde: Long? = null,
    val orangeLatestSolde: Long? = null,
    val airtelLatestSolde: Long? = null,
    val combinedSoldeToday: Long = 0L,
    val hasAnyCombinedSolde: Boolean = false,
    val combinedSoldeYesterday: Long? = null,
    val soldeDiffVsYesterday: Long? = null,
    val soldePercentVsYesterday: Double? = null,
    val depotPercent: Int = 0,
    val retraitPercent: Int = 0,
    val comparisonSummary: String = "Tsy mbola misy fifanakalozana",
    val transactionCount: Int = 0
)

data class CashPointUiState(
    val periodMode: PeriodMode = PeriodMode.DAILY,
    val periodOffset: Int = 0,
    val dashboardOperatorFilter: OperatorFilter = OperatorFilter.ALL,
    val metrics: DashboardMetrics = DashboardMetrics(),
    val periodTransactions: List<MvolaTransactionEntity> = emptyList(),
    val pendingValidationTransactions: List<MvolaTransactionEntity> = emptyList(),
    val allTransactionsCount: Int = 0,
    val latestTransactionDateText: String? = null,
    val searchQuery: String = "",
    val selectedDateStartMillis: Long? = null,
    val ledgerOperatorFilter: OperatorFilter = OperatorFilter.ALL,
    val typeFilter: TypeFilter = TypeFilter.ALL,
    val ledgerViewMode: LedgerViewMode = LedgerViewMode.TABLE,
    val filteredTransactions: List<MvolaTransactionEntity> = emptyList(),
    val feeBrackets: List<FeeBracketEntity> = emptyList(),
    val factureBrackets: List<FactureBracketEntity> = emptyList(),
    val isImporting: Boolean = false,
    val statusMessage: String? = null
)

private data class FilterState(
    val periodMode: PeriodMode = PeriodMode.DAILY,
    val periodOffset: Int = 0,
    val dashboardOperatorFilter: OperatorFilter = OperatorFilter.ALL,
    val searchQuery: String = "",
    val selectedDateStartMillis: Long? = null,
    val ledgerOperatorFilter: OperatorFilter = OperatorFilter.ALL,
    val typeFilter: TypeFilter = TypeFilter.ALL,
    val ledgerViewMode: LedgerViewMode = LedgerViewMode.TABLE,
    val isImporting: Boolean = false,
    val statusMessage: String? = null
)

class CashPointViewModel(
    private val repository: CashPointRepository,
    private val nowMillisProvider: () -> Long = { System.currentTimeMillis() }
) : ViewModel() {

    private val filterState = MutableStateFlow(FilterState())

    init {
        viewModelScope.launch {
            repository.ensureDefaultFeeBrackets()
            val repaired = repository.repairFutureDatedTransactions(nowMillisProvider())
            repository.recalculateAllDepotProfits()
            repository.recalculateAllFactureProfits()
            if (repaired > 0) {
                filterState.update {
                    it.copy(statusMessage = "Nahitsy ho taona marina ny SMS miisa $repaired.")
                }
            }
        }
    }

    val uiState: StateFlow<CashPointUiState> = combine(
        repository.allTransactions,
        repository.feeBrackets,
        repository.factureBrackets,
        filterState
    ) { transactions, brackets, factureBrackets, filters ->
        val nowMillis = nowMillisProvider()
        val (startMillis, endMillis) = Formatters.periodBounds(filters.periodMode, filters.periodOffset, nowMillis)
        val periodTx = transactions.filter { tx ->
            tx.timestampMillis in startMillis until endMillis &&
                matchesOperator(tx, filters.dashboardOperatorFilter)
        }
        val operatorScopedAll = transactions.filter { matchesOperator(it, filters.dashboardOperatorFilter) }
        val metrics = computeMetrics(
            periodLabel = Formatters.periodDisplayLabel(filters.periodMode, filters.periodOffset, nowMillis),
            periodTransactions = periodTx,
            allOperatorTransactions = operatorScopedAll,
            allTransactions = transactions,
            nowMillis = nowMillis
        )

        val pendingList = transactions.filter { it.needsValidation }

        val query = filters.searchQuery.trim().lowercase()
        val dateStart = filters.selectedDateStartMillis
        val dateEnd = dateStart?.let { Formatters.dayEndFromStart(it) }
        val filtered = transactions.filter { tx ->
            val matchesOp = matchesOperator(tx, filters.ledgerOperatorFilter)
            val matchesType = when (filters.typeFilter) {
                TypeFilter.ALL -> true
                TypeFilter.AFINDRA ->
                    tx.type == TransactionType.TRANSFERT_MIDITRA ||
                        tx.type == TransactionType.TRANSFERT_MIVOAKA
                TypeFilter.DEPOT -> tx.type == TransactionType.DEPOT
                TypeFilter.RETRAIT -> tx.type == TransactionType.RETRAIT
                TypeFilter.FAHANA -> tx.type == TransactionType.FAHANA
                TypeFilter.FACTURE -> tx.type == TransactionType.FACTURE
                TypeFilter.TRANSFERT_MIDITRA -> tx.type == TransactionType.TRANSFERT_MIDITRA
                TypeFilter.TRANSFERT_MIVOAKA -> tx.type == TransactionType.TRANSFERT_MIVOAKA
                TypeFilter.PENDING_VALIDATION -> tx.needsValidation
            }
            val matchesDate = dateStart == null || dateEnd == null ||
                tx.timestampMillis in dateStart until dateEnd
            val matchesQuery = query.isEmpty() ||
                tx.name.lowercase().contains(query) ||
                tx.phoneNumber.lowercase().contains(query) ||
                tx.refId.lowercase().contains(query) ||
                tx.dateText.lowercase().contains(query) ||
                tx.operator.label.lowercase().contains(query) ||
                tx.rawSms.lowercase().contains(query)
            matchesOp && matchesType && matchesDate && matchesQuery
        }

        CashPointUiState(
            periodMode = filters.periodMode,
            periodOffset = filters.periodOffset,
            dashboardOperatorFilter = filters.dashboardOperatorFilter,
            metrics = metrics,
            periodTransactions = periodTx,
            pendingValidationTransactions = pendingList,
            allTransactionsCount = transactions.size,
            latestTransactionDateText = transactions.firstOrNull()?.dateText,
            searchQuery = filters.searchQuery,
            selectedDateStartMillis = filters.selectedDateStartMillis,
            ledgerOperatorFilter = filters.ledgerOperatorFilter,
            typeFilter = filters.typeFilter,
            ledgerViewMode = filters.ledgerViewMode,
            filteredTransactions = filtered,
            feeBrackets = brackets,
            factureBrackets = factureBrackets,
            isImporting = filters.isImporting,
            statusMessage = filters.statusMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CashPointUiState()
    )

    private fun matchesOperator(tx: MvolaTransactionEntity, filter: OperatorFilter): Boolean {
        return when (filter) {
            OperatorFilter.ALL -> true
            OperatorFilter.MVOLA -> tx.operator == OperatorType.MVOLA
            OperatorFilter.ORANGE_MONEY -> tx.operator == OperatorType.ORANGE_MONEY
            OperatorFilter.AIRTEL_MONEY -> tx.operator == OperatorType.AIRTEL_MONEY
            OperatorFilter.CASH -> tx.operator == OperatorType.CASH
        }
    }

    private fun computeMetrics(
        periodLabel: String,
        periodTransactions: List<MvolaTransactionEntity>,
        allOperatorTransactions: List<MvolaTransactionEntity>,
        allTransactions: List<MvolaTransactionEntity>,
        nowMillis: Long
    ): DashboardMetrics {
        var totalDepot = 0L
        var depotCount = 0
        var totalRetrait = 0L
        var retraitCount = 0
        var totalFahana = 0L
        var fahanaCount = 0
        var totalFacture = 0L
        var factureCount = 0
        var totalTransfertMiditra = 0L
        var transfertMiditraCount = 0
        var totalTransfertMivoaka = 0L
        var transfertMivoakaCount = 0
        var totalProfit = 0L
        var totalBonus = 0L
        var totalFrais = 0L

        for (tx in periodTransactions) {
            when (tx.type) {
                TransactionType.DEPOT -> {
                    totalDepot += tx.amountH
                    depotCount++
                }
                TransactionType.RETRAIT -> {
                    totalRetrait += tx.amountH
                    retraitCount++
                }
                TransactionType.FAHANA -> {
                    totalFahana += tx.amountH
                    fahanaCount++
                }
                TransactionType.FACTURE -> {
                    totalFacture += tx.amountH
                    factureCount++
                }
                TransactionType.TRANSFERT_MIDITRA -> {
                    totalTransfertMiditra += tx.amountH
                    transfertMiditraCount++
                }
                TransactionType.TRANSFERT_MIVOAKA -> {
                    totalTransfertMivoaka += tx.amountH
                    transfertMivoakaCount++
                }
            }
            totalProfit += tx.tombonyM
            totalBonus += tx.bonusI
            totalFrais += tx.fraisJ
        }

        val combinedDepotRetrait = totalDepot + totalRetrait
        val depotPct: Int
        val retraitPct: Int
        val comparisonSummary: String
        if (combinedDepotRetrait > 0L) {
            depotPct = ((totalDepot * 100.0) / combinedDepotRetrait).roundToInt().coerceIn(0, 100)
            retraitPct = 100 - depotPct
            comparisonSummary = when {
                depotPct > retraitPct -> "Ny Dépôt no ambony ($depotPct% vs $retraitPct%)"
                retraitPct > depotPct -> "Ny Retrait no ambony ($retraitPct% vs $depotPct%)"
                else -> "Mitovy ny Dépôt sy Retrait (50% vs 50%)"
            }
        } else {
            depotPct = 0
            retraitPct = 0
            comparisonSummary = "Tsy mbola misy Dépôt na Retrait amin'ity vanim-potoana ity"
        }

        val volaMiditraTotal = totalRetrait + totalTransfertMiditra
        val volaMiditraCount = retraitCount + transfertMiditraCount
        val volaMivoakaTotal = totalDepot + totalFahana + totalFacture + totalTransfertMivoaka
        val volaMivoakaCount = depotCount + fahanaCount + factureCount + transfertMivoakaCount

        val latestSolde = periodTransactions.firstOrNull()?.solde ?: allOperatorTransactions.firstOrNull()?.solde

        val (todayStart, todayEnd) = Formatters.periodBounds(PeriodMode.DAILY, 0, nowMillis)
        val mvolaLatest = allTransactions.firstOrNull {
            it.operator == OperatorType.MVOLA && it.timestampMillis < todayEnd
        }?.solde ?: allTransactions.firstOrNull { it.operator == OperatorType.MVOLA }?.solde
        val orangeLatest = allTransactions.firstOrNull {
            it.operator == OperatorType.ORANGE_MONEY && it.timestampMillis < todayEnd
        }?.solde ?: allTransactions.firstOrNull { it.operator == OperatorType.ORANGE_MONEY }?.solde
        val airtelLatest = allTransactions.firstOrNull {
            it.operator == OperatorType.AIRTEL_MONEY && it.timestampMillis < todayEnd
        }?.solde ?: allTransactions.firstOrNull { it.operator == OperatorType.AIRTEL_MONEY }?.solde

        val hasAnySolde = mvolaLatest != null || orangeLatest != null || airtelLatest != null
        val combinedToday = (mvolaLatest ?: 0L) + (orangeLatest ?: 0L) + (airtelLatest ?: 0L)

        val mvolaYesterday = allTransactions.firstOrNull {
            it.operator == OperatorType.MVOLA && it.timestampMillis < todayStart
        }?.solde
        val orangeYesterday = allTransactions.firstOrNull {
            it.operator == OperatorType.ORANGE_MONEY && it.timestampMillis < todayStart
        }?.solde
        val airtelYesterday = allTransactions.firstOrNull {
            it.operator == OperatorType.AIRTEL_MONEY && it.timestampMillis < todayStart
        }?.solde
        val hasYesterdaySolde = mvolaYesterday != null || orangeYesterday != null || airtelYesterday != null
        val combinedYesterday = if (hasYesterdaySolde) {
            (mvolaYesterday ?: 0L) + (orangeYesterday ?: 0L) + (airtelYesterday ?: 0L)
        } else {
            null
        }
        val soldeDiff = if (hasAnySolde && combinedYesterday != null) {
            combinedToday - combinedYesterday
        } else {
            null
        }
        val soldePercent = if (soldeDiff != null && combinedYesterday != null && combinedYesterday > 0L) {
            (soldeDiff * 100.0) / combinedYesterday.toDouble()
        } else {
            null
        }

        return DashboardMetrics(
            periodLabel = periodLabel,
            totalDepot = totalDepot,
            depotCount = depotCount,
            totalRetrait = totalRetrait,
            retraitCount = retraitCount,
            totalFahana = totalFahana,
            fahanaCount = fahanaCount,
            totalFacture = totalFacture,
            factureCount = factureCount,
            totalTransfertMiditra = totalTransfertMiditra,
            transfertMiditraCount = transfertMiditraCount,
            totalTransfertMivoaka = totalTransfertMivoaka,
            transfertMivoakaCount = transfertMivoakaCount,
            volaMiditraTotal = volaMiditraTotal,
            volaMiditraCount = volaMiditraCount,
            volaMivoakaTotal = volaMivoakaTotal,
            volaMivoakaCount = volaMivoakaCount,
            totalProfit = totalProfit,
            totalBonus = totalBonus,
            totalFrais = totalFrais,
            latestSolde = latestSolde,
            mvolaLatestSolde = mvolaLatest,
            orangeLatestSolde = orangeLatest,
            airtelLatestSolde = airtelLatest,
            combinedSoldeToday = combinedToday,
            hasAnyCombinedSolde = hasAnySolde,
            combinedSoldeYesterday = combinedYesterday,
            soldeDiffVsYesterday = soldeDiff,
            soldePercentVsYesterday = soldePercent,
            depotPercent = depotPct,
            retraitPercent = retraitPct,
            comparisonSummary = comparisonSummary,
            transactionCount = periodTransactions.size
        )
    }

    fun setPeriodMode(mode: PeriodMode) {
        filterState.update { it.copy(periodMode = mode, periodOffset = 0) }
    }

    fun stepPeriod(delta: Int) {
        filterState.update { it.copy(periodOffset = it.periodOffset + delta) }
    }

    fun resetPeriodToCurrent() {
        filterState.update { it.copy(periodOffset = 0) }
    }

    fun setDashboardOperatorFilter(filter: OperatorFilter) {
        filterState.update { it.copy(dashboardOperatorFilter = filter) }
    }

    fun setLedgerOperatorFilter(filter: OperatorFilter) {
        filterState.update { it.copy(ledgerOperatorFilter = filter) }
    }

    fun setSearchQuery(query: String) {
        filterState.update { it.copy(searchQuery = query) }
    }

    fun setSelectedDateStartMillis(dayStartMillis: Long?) {
        filterState.update { it.copy(selectedDateStartMillis = dayStartMillis) }
    }

    fun setTypeFilter(filter: TypeFilter) {
        filterState.update { it.copy(typeFilter = filter) }
    }

    fun focusLedgerOnType(type: TransactionType) {
        val targetFilter = when (type) {
            TransactionType.TRANSFERT_MIDITRA,
            TransactionType.TRANSFERT_MIVOAKA -> TypeFilter.AFINDRA
            TransactionType.DEPOT -> TypeFilter.DEPOT
            TransactionType.RETRAIT -> TypeFilter.RETRAIT
            TransactionType.FAHANA -> TypeFilter.FAHANA
            TransactionType.FACTURE -> TypeFilter.FACTURE
        }
        filterState.update {
            it.copy(
                searchQuery = "",
                selectedDateStartMillis = null,
                ledgerOperatorFilter = OperatorFilter.ALL,
                typeFilter = targetFilter
            )
        }
    }

    fun setLedgerViewMode(mode: LedgerViewMode) {
        filterState.update { it.copy(ledgerViewMode = mode) }
    }

    fun previewDepotValidation(tx: MvolaTransactionEntity, fraisJ: Long): MvolaTransactionEntity {
        return ProfitCalculator.validateDepot(tx, fraisJ, uiState.value.feeBrackets)
    }

    fun validateDepotTransaction(tx: MvolaTransactionEntity, fraisJ: Long) {
        viewModelScope.launch {
            repository.validateDepotTransaction(tx, fraisJ)
            val kind = if (tx.type == TransactionType.TRANSFERT_MIVOAKA) "Afindra" else "Dépôt"
            filterState.update {
                it.copy(statusMessage = "Voamarina ny $kind ${tx.operator.shortLabel} (${tx.refId}).")
            }
        }
    }

    fun updateFactureTransaction(
        tx: MvolaTransactionEntity,
        bonusI: Long,
        fraisJ: Long,
        saranyK: Long = tx.mandefaSyMakaK
    ) {
        viewModelScope.launch {
            repository.updateFactureTransaction(tx, bonusI, fraisJ, saranyK)
            val profit = saranyK.coerceAtLeast(0L) - fraisJ.coerceAtLeast(0L) + bonusI.coerceAtLeast(0L)
            filterState.update {
                it.copy(statusMessage = "Voahova ny kajy Faktiora (${tx.refId}): Tombony ${Formatters.formatAr(profit)}.")
            }
        }
    }

    fun previewManualProfit(
        operator: OperatorType,
        type: TransactionType,
        amountH: Long,
        bonusI: Long,
        fraisJ: Long
    ): Long {
        val state = uiState.value
        val dummy = ParsedSms(
            operator = operator,
            type = type,
            refId = "PREVIEW",
            solde = 0L,
            name = "",
            phoneNumber = "",
            dateText = "",
            timeText = "",
            timestampMillis = 0L,
            amountH = amountH,
            bonusI = bonusI,
            fraisJ = fraisJ,
            needsValidation = false,
            rawSms = ""
        )
        return ProfitCalculator.calculate(dummy, state.feeBrackets, state.factureBrackets).tombonyM
    }

    fun addManualTransaction(
        operator: OperatorType,
        type: TransactionType,
        senderPhone: String,
        customerInput: String,
        amountH: Long,
        bonusI: Long,
        fraisJ: Long,
        refId: String,
        timestampMillis: Long,
        note: String
    ) {
        if (amountH <= 0L) return
        viewModelScope.launch {
            val phoneMatch = Regex("""\+?\d{8,13}""").find(customerInput)
            val fallbackName = "${type.label} ${operator.shortLabel}"
            val phoneNumber = phoneMatch?.value?.trim().orEmpty()
            val displayName = if (phoneMatch != null) {
                customerInput.removeRange(phoneMatch.range).trim(' ', '-', '/', '•', ',').ifEmpty { fallbackName }
            } else {
                customerInput.trim().ifEmpty { fallbackName }
            }

            val finalRefId = refId.trim().ifEmpty {
                val now = nowMillisProvider()
                val stamp = SimpleDateFormat("yyMMddHHmmss", Locale.US).format(Date(now))
                val suffix = (now % 1000L).toString().padStart(3, '0')
                "MAN-$stamp-$suffix"
            }

            val rawSummary = buildList {
                add("Fampidirana tanana (${operator.label} • ${type.label})")
                if (senderPhone.isNotBlank()) add("Mandefa: ${senderPhone.trim()}")
                if (note.isNotBlank()) add("Fanamarihana: ${note.trim()}")
            }.joinToString(" • ")

            val parsed = ParsedSms(
                operator = operator,
                type = type,
                refId = finalRefId,
                solde = 0L,
                name = displayName,
                phoneNumber = phoneNumber,
                dateText = MvolaSmsParser.formatDate(timestampMillis),
                timeText = MvolaSmsParser.formatTime(timestampMillis),
                timestampMillis = timestampMillis,
                amountH = amountH,
                bonusI = bonusI,
                fraisJ = fraisJ,
                needsValidation = false,
                rawSms = rawSummary
            )
            val isManualFacture = type == TransactionType.FACTURE && (bonusI > 0L || fraisJ > 0L)
            val inserted = repository.saveManualTransaction(parsed, manualOverride = isManualFacture)
            val msg = if (inserted) {
                "Voatahiry ny ${type.label} ${operator.shortLabel} (${Formatters.formatAr(amountH)})!"
            } else {
                "Efa voatahiry teo aloha io Ref io ($finalRefId)."
            }
            filterState.update { it.copy(statusMessage = msg) }
        }
    }

    fun ingestPastedSms(rawText: String) {
        viewModelScope.launch {
            val summary = repository.ingestPastedText(rawText)
            val msg = when {
                summary.parsedCount == 0 ->
                    "Tsy nahitana endrika SMS MVola, Orange Money, na Airtel Money azo vakiana."
                summary.insertedCount == 0 ->
                    "Efa voatahiry teo aloha ny Ref rehetra (${summary.duplicateCount} mitovy)."
                summary.duplicateCount > 0 ->
                    "SMS vaovao ${summary.insertedCount} voaray (${summary.duplicateCount} efa tao)."
                else ->
                    "SMS vaovao ${summary.insertedCount} voaray sy voakajy tsara!"
            }
            filterState.update { it.copy(statusMessage = msg) }
        }
    }

    fun importInboxMessages(messages: List<Pair<String, Long>>) {
        viewModelScope.launch {
            filterState.update { it.copy(isImporting = true) }
            try {
                val summary = repository.ingestSmsMessages(messages)
                val repaired = repository.repairFutureDatedTransactions(nowMillisProvider())
                val allStored = repository.allTransactions.first()
                val (todayStart, todayEnd) = Formatters.periodBounds(PeriodMode.DAILY, 0, nowMillisProvider())
                val todayCount = allStored.count { it.timestampMillis in todayStart until todayEnd }
                val totalCount = allStored.size
                val repairedNote = if (repaired > 0) " (nahitsy taona: $repaired)" else ""
                val msg = when {
                    summary.parsedCount == 0 ->
                        "Nojerena SMS ${messages.size}, 0 no voafantatra. Rehetra: $totalCount, androany: $todayCount$repairedNote."
                    summary.insertedCount == 0 ->
                        "Efa ao daholo (${summary.duplicateCount} mitovy). Rehetra: $totalCount, androany: $todayCount$repairedNote."
                    summary.duplicateCount > 0 ->
                        "SMS vaovao ${summary.insertedCount} nampidirina (${summary.duplicateCount} efa tao). Androany: $todayCount$repairedNote."
                    else ->
                        "SMS vaovao ${summary.insertedCount} nampidirina! Androany: $todayCount, rehetra: $totalCount$repairedNote."
                }
                filterState.update { it.copy(isImporting = false, statusMessage = msg) }
            } catch (e: Exception) {
                val detail = "${e.javaClass.simpleName}: ${e.message?.take(60) ?: ""}".trim()
                filterState.update {
                    it.copy(
                        isImporting = false,
                        statusMessage = "Olana SMS ($detail)"
                    )
                }
            }
        }
    }

    fun syncRecentInboxSilently(messages: List<Pair<String, Long>>) {
        if (messages.isEmpty()) return
        viewModelScope.launch {
            try {
                val summary = repository.ingestSmsMessages(messages)
                if (summary.insertedCount > 0) {
                    filterState.update {
                        it.copy(statusMessage = "SMS vaovao ${summary.insertedCount} voaray ho azy!")
                    }
                }
            } catch (_: Exception) {
                // Silent background sync skips transient read errors
            }
        }
    }

    fun deleteTransaction(id: Long) {
        viewModelScope.launch {
            repository.deleteTransaction(id)
            filterState.update { it.copy(statusMessage = "Voafafa ilay fifanakalozana.") }
        }
    }

    fun saveFeeBracket(bracket: FeeBracketEntity) {
        viewModelScope.launch {
            repository.saveFeeBracket(bracket)
            val updatedCount = repository.recalculateAllDepotProfits()
            val suffix = if (updatedCount > 0) " ($updatedCount Dépôt/Afindra nohavaozina kajy)" else ""
            filterState.update { it.copy(statusMessage = "Voatahiry ny sokajy sarany$suffix.") }
        }
    }

    fun deleteFeeBracket(id: Long) {
        viewModelScope.launch {
            repository.deleteFeeBracket(id)
            filterState.update { it.copy(statusMessage = "Voafafa ilay sokajy sarany.") }
        }
    }

    fun resetFeeBrackets() {
        viewModelScope.launch {
            repository.resetFeeBracketsToDefault()
            val updatedCount = repository.recalculateAllDepotProfits()
            val suffix = if (updatedCount > 0) " ($updatedCount Dépôt/Afindra nohavaozina kajy)" else ""
            filterState.update { it.copy(statusMessage = "Naverina ny tabilao sarany fototra$suffix.") }
        }
    }

    fun recalculateDepotProfits() {
        viewModelScope.launch {
            val depotCount = repository.recalculateAllDepotProfits()
            val factureCount = repository.recalculateAllFactureProfits()
            filterState.update {
                it.copy(
                    statusMessage = "Vita ny kajy vaovao: Dépôt/Afindra $depotCount, Faktiora $factureCount."
                )
            }
        }
    }

    fun saveFactureBracket(bracket: FactureBracketEntity) {
        viewModelScope.launch {
            repository.saveFactureBracket(bracket)
            val updatedCount = repository.recalculateAllFactureProfits()
            val suffix = if (updatedCount > 0) " ($updatedCount Faktiora nohavaozina kajy)" else ""
            filterState.update { it.copy(statusMessage = "Voatahiry ny sokajy Faktiora$suffix.") }
        }
    }

    fun deleteFactureBracket(id: Long) {
        viewModelScope.launch {
            repository.deleteFactureBracket(id)
            filterState.update { it.copy(statusMessage = "Voafafa ilay sokajy Faktiora.") }
        }
    }

    fun resetFactureBrackets() {
        viewModelScope.launch {
            repository.resetFactureBracketsToDefault()
            val updatedCount = repository.recalculateAllFactureProfits()
            val suffix = if (updatedCount > 0) " ($updatedCount Faktiora nohavaozina kajy)" else ""
            filterState.update { it.copy(statusMessage = "Naverina ny tabilao Faktiora fototra$suffix.") }
        }
    }

    fun recalculateFactureProfits() {
        viewModelScope.launch {
            val factureCount = repository.recalculateAllFactureProfits()
            filterState.update {
                it.copy(statusMessage = "Vita ny kajy vaovao ho an'ny Faktiora miisa $factureCount.")
            }
        }
    }

    fun setAllFactureBracketsFraisJ(fraisJ: Long) {
        viewModelScope.launch {
            val safeJ = fraisJ.coerceAtLeast(0L)
            repository.setAllFactureBracketsFraisJ(safeJ)
            val updatedCount = repository.recalculateAllFactureProfits()
            val suffix = if (updatedCount > 0) " ($updatedCount Faktiora nohavaozina kajy)" else ""
            filterState.update {
                it.copy(statusMessage = "Ovaina ho ${Formatters.formatAr(safeJ)} ny vola miala rehetra$suffix.")
            }
        }
    }

    fun setAllFactureBracketsSaranyK(saranyK: Long) {
        viewModelScope.launch {
            val safeK = saranyK.coerceAtLeast(0L)
            repository.setAllFactureBracketsSaranyK(safeK)
            val updatedCount = repository.recalculateAllFactureProfits()
            val suffix = if (updatedCount > 0) " ($updatedCount Faktiora nohavaozina kajy)" else ""
            filterState.update {
                it.copy(statusMessage = "Ovaina ho ${Formatters.formatAr(safeK)} ny sarany rehetra$suffix.")
            }
        }
    }

    suspend fun buildBackupJson(): String = repository.exportBackupJson()

    fun restoreBackupJson(jsonText: String) {
        viewModelScope.launch {
            val summary = repository.importBackupJson(jsonText)
            val msg = if (!summary.success) {
                "Rakitra tahiry tsy mety na simba."
            } else {
                "Tahiry tafiditra: ${summary.insertedTransactions} vaovao (${summary.skippedDuplicates} efa tao), sokajy ${summary.restoredBrackets}."
            }
            filterState.update { it.copy(statusMessage = msg) }
        }
    }

    fun postStatusMessage(message: String) {
        filterState.update { it.copy(statusMessage = message) }
    }

    fun clearStatusMessage() {
        filterState.update { it.copy(statusMessage = null) }
    }

    fun buildCsvContent(): String {
        return CsvExporter.toCsvString(uiState.value.filteredTransactions)
    }

    fun buildXlsxBytes(shopName: String, shopPhone: String): ByteArray {
        return XlsxExporter.toXlsxBytes(
            transactions = uiState.value.filteredTransactions,
            shopName = shopName,
            shopPhone = shopPhone
        )
    }

    companion object {
        fun provideFactory(repository: CashPointRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return CashPointViewModel(repository) as T
                }
            }
    }
}
