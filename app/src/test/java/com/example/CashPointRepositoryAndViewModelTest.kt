package com.example

import com.example.data.local.DefaultFactureBrackets
import com.example.data.local.DefaultFeeBrackets
import com.example.data.local.FactureBracketEntity
import com.example.data.local.FeeBracketEntity
import com.example.data.local.MvolaDao
import com.example.data.local.MvolaTransactionEntity
import com.example.data.local.OperatorType
import com.example.data.local.ShopProfileStore
import com.example.data.local.TransactionType
import com.example.data.parser.MvolaSmsParser
import com.example.data.repository.CashPointRepository
import com.example.ui.model.Formatters
import com.example.ui.model.PeriodMode
import com.example.ui.viewmodel.CashPointViewModel
import com.example.ui.viewmodel.OperatorFilter
import com.example.ui.viewmodel.TypeFilter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class FakeMvolaDao : MvolaDao {
    private val transactions = MutableStateFlow<List<MvolaTransactionEntity>>(emptyList())
    private val brackets = MutableStateFlow<List<FeeBracketEntity>>(emptyList())
    private val factureBrackets = MutableStateFlow<List<FactureBracketEntity>>(emptyList())
    private var nextTxId = 1L
    private var nextBracketId = 1L
    private var nextFactureBracketId = 1L

    override fun observeAllTransactions(): Flow<List<MvolaTransactionEntity>> =
        transactions.map { list ->
            list.sortedWith(compareByDescending<MvolaTransactionEntity> { it.timestampMillis }.thenByDescending { it.id })
        }

    override suspend fun getAllTransactionsOnce(): List<MvolaTransactionEntity> = transactions.value

    override suspend fun getTransactionsByTypeOnce(type: TransactionType): List<MvolaTransactionEntity> =
        transactions.value.filter { it.type == type }

    override suspend fun getTransactionsAfterOnce(cutoffMillis: Long): List<MvolaTransactionEntity> =
        transactions.value.filter { it.timestampMillis > cutoffMillis }

    override suspend fun insertTransaction(transaction: MvolaTransactionEntity): Long {
        if (transactions.value.any { it.refId == transaction.refId }) return -1L
        val saved = transaction.copy(id = nextTxId++)
        transactions.value = transactions.value + saved
        return saved.id
    }

    override suspend fun insertTransactions(transactions: List<MvolaTransactionEntity>): List<Long> =
        transactions.map { insertTransaction(it) }

    override suspend fun updateTransaction(transaction: MvolaTransactionEntity) {
        transactions.value = transactions.value.map { if (it.id == transaction.id) transaction else it }
    }

    override suspend fun updateTransactions(transactions: List<MvolaTransactionEntity>) {
        val mapById = transactions.associateBy { it.id }
        this.transactions.value = this.transactions.value.map { mapById[it.id] ?: it }
    }

    override suspend fun deleteTransactionById(id: Long) {
        transactions.value = transactions.value.filterNot { it.id == id }
    }

    override fun observeFeeBrackets(): Flow<List<FeeBracketEntity>> =
        brackets.map { list -> list.sortedBy { it.minAmount } }

    override suspend fun getFeeBracketsOnce(): List<FeeBracketEntity> =
        brackets.value.sortedBy { it.minAmount }

    override suspend fun countFeeBrackets(): Int = brackets.value.size

    override suspend fun insertFeeBracket(bracket: FeeBracketEntity): Long {
        val id = if (bracket.id == 0L) nextBracketId++ else bracket.id
        val saved = bracket.copy(id = id)
        brackets.value = brackets.value.filterNot { it.id == id } + saved
        return id
    }

    override suspend fun insertFeeBrackets(brackets: List<FeeBracketEntity>) {
        brackets.forEach { insertFeeBracket(it) }
    }

    override suspend fun updateFeeBracket(bracket: FeeBracketEntity) {
        brackets.value = brackets.value.map { if (it.id == bracket.id) bracket else it }
    }

    override suspend fun deleteFeeBracketById(id: Long) {
        brackets.value = brackets.value.filterNot { it.id == id }
    }

    override suspend fun deleteAllFeeBrackets() {
        brackets.value = emptyList()
    }

    override fun observeFactureBrackets(): Flow<List<FactureBracketEntity>> =
        factureBrackets.map { list -> list.sortedWith(compareBy<FactureBracketEntity> { it.minAmount }.thenBy { it.maxAmount }) }

    override suspend fun getFactureBracketsOnce(): List<FactureBracketEntity> =
        factureBrackets.value.sortedWith(compareBy<FactureBracketEntity> { it.minAmount }.thenBy { it.maxAmount })

    override suspend fun countFactureBrackets(): Int = factureBrackets.value.size

    override suspend fun insertFactureBracket(bracket: FactureBracketEntity): Long {
        val id = if (bracket.id == 0L) nextFactureBracketId++ else bracket.id
        val saved = bracket.copy(id = id)
        factureBrackets.value = factureBrackets.value.filterNot { it.id == id } + saved
        return id
    }

    override suspend fun insertFactureBrackets(brackets: List<FactureBracketEntity>) {
        brackets.forEach { insertFactureBracket(it) }
    }

    override suspend fun updateFactureBracket(bracket: FactureBracketEntity) {
        factureBrackets.value = factureBrackets.value.map { if (it.id == bracket.id) bracket else it }
    }

    override suspend fun deleteFactureBracketById(id: Long) {
        factureBrackets.value = factureBrackets.value.filterNot { it.id == id }
    }

    override suspend fun deleteAllFactureBrackets() {
        factureBrackets.value = emptyList()
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class CashPointRepositoryAndViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var dao: FakeMvolaDao
    private lateinit var repository: CashPointRepository

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        dao = FakeMvolaDao()
        repository = CashPointRepository(dao, parseDispatcher = testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `repository seeds 13 brackets and deduplicates identical refId`() = runTest {
        repository.ensureDefaultFeeBrackets()
        assertEquals(DefaultFeeBrackets.ALL.size, dao.getFeeBracketsOnce().size)

        val sms = "Vous avez credite JEAN HONORE (0340328503) de 31 300 Ar le 01/06/26 a 08:29. Bonus: 292 Ar. Solde : 3 444 747 Ar. Frais: 500 Ar. Ref: 1439414360"
        assertTrue(repository.ingestSingleSms(sms))
        assertFalse(repository.ingestSingleSms(sms))

        val stored = repository.allTransactions.first()
        assertEquals(1, stored.size)
        assertEquals(1_092L, stored.first().tombonyM)
    }

    @Test
    fun `viewmodel filters by operator, pending validation, and validates orange depot`() = runTest {
        val viewModel = CashPointViewModel(repository)
        val collectJob = launch { viewModel.uiState.collect {} }

        val smsBatch = """
            Vous avez credite JEAN HONORE (0340328503) de 31 300 Ar le 01/06/26 a 08:29. Bonus: 292 Ar. Solde : 3 444 747 Ar. Frais: 500 Ar. Ref: 1439414360
            Depot de 20550 Ar vers le 0326955991 reussi. Commission: 188 Ar. Nouveau Solde : 1207901 Ar. Trans Id: CI261201.1727.C91649.
            Depot de Ar10000 pour Tolotriniaina FANOMEZANTSOA *32910698.Commission 170 Ar.Solde Ar981337 ID:CI261204.0830.A12345
        """.trimIndent()

        viewModel.ingestPastedSms(smsBatch)
        advanceUntilIdle()

        assertEquals(3, viewModel.uiState.value.allTransactionsCount)
        assertEquals(2, viewModel.uiState.value.pendingValidationTransactions.size)

        viewModel.setLedgerOperatorFilter(OperatorFilter.AIRTEL_MONEY)
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.filteredTransactions.size)
        assertEquals(OperatorType.AIRTEL_MONEY, viewModel.uiState.value.filteredTransactions.first().operator)

        viewModel.setLedgerOperatorFilter(OperatorFilter.ALL)
        viewModel.setTypeFilter(TypeFilter.PENDING_VALIDATION)
        advanceUntilIdle()
        assertEquals(2, viewModel.uiState.value.filteredTransactions.size)

        val orangeDepot = viewModel.uiState.value.pendingValidationTransactions.first {
            it.operator == OperatorType.ORANGE_MONEY
        }
        viewModel.validateDepotTransaction(orangeDepot, fraisJ = 400L)
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.pendingValidationTransactions.size)
        collectJob.cancel()
    }

    @Test
    fun `repository seeds facture brackets and silent sync handles consecutive merged sms`() = runTest {
        repository.ensureDefaultFeeBrackets()
        assertEquals(DefaultFactureBrackets.ALL.size, dao.getFactureBracketsOnce().size)

        val now = System.currentTimeMillis()
        val mergedBody = """
            25 000 Ar recu de TSIORY 0387661205 le 06/12/26 a 10:24. Raison: 2. Solde: 1 332 807 Ar. Ref 12152478764
            5 000 Ar envoye a TSIORY 0387661205 le 06/12/26 a 11:49. Frais: 25 Ar. Raison: 2. Solde: 216 926 Ar. Ref: 12157090190
        """.trimIndent()

        val summary = repository.ingestSmsMessages(listOf(mergedBody to now))
        assertEquals(2, summary.parsedCount)
        assertEquals(2, summary.insertedCount)
    }

    @Test
    fun `viewmodel calculates combined 3-operator solde, yesterday vs today percentage, and date filter`() = runTest {
        val now = 1_765_000_000_000L
        val (todayStart, _) = Formatters.periodBounds(PeriodMode.DAILY, 0, now)
        val (yesterdayStart, _) = Formatters.periodBounds(PeriodMode.DAILY, -1, now)

        dao.insertTransactions(
            listOf(
                MvolaTransactionEntity(
                    operator = OperatorType.MVOLA,
                    type = TransactionType.RETRAIT,
                    refId = "Y1",
                    solde = 500_000L,
                    name = "Omaly MVola",
                    phoneNumber = "0341111111",
                    dateText = "07/12/26",
                    timeText = "10:00",
                    amountH = 50_000L,
                    bonusI = 500L,
                    fraisJ = 0L,
                    mandefaSyMakaK = 0L,
                    vidinyMakaL = 0L,
                    tombonyM = 500L,
                    timestampMillis = yesterdayStart + 3_600_000L,
                    rawSms = "raw"
                ),
                MvolaTransactionEntity(
                    operator = OperatorType.ORANGE_MONEY,
                    type = TransactionType.RETRAIT,
                    refId = "Y2",
                    solde = 300_000L,
                    name = "Omaly Orange",
                    phoneNumber = "0321111111",
                    dateText = "07/12/26",
                    timeText = "11:00",
                    amountH = 20_000L,
                    bonusI = 200L,
                    fraisJ = 0L,
                    mandefaSyMakaK = 0L,
                    vidinyMakaL = 0L,
                    tombonyM = 200L,
                    timestampMillis = yesterdayStart + 7_200_000L,
                    rawSms = "raw"
                ),
                MvolaTransactionEntity(
                    operator = OperatorType.AIRTEL_MONEY,
                    type = TransactionType.RETRAIT,
                    refId = "Y3",
                    solde = 200_000L,
                    name = "Omaly Airtel",
                    phoneNumber = "*33111111",
                    dateText = "07/12/26",
                    timeText = "12:00",
                    amountH = 10_000L,
                    bonusI = 100L,
                    fraisJ = 0L,
                    mandefaSyMakaK = 0L,
                    vidinyMakaL = 0L,
                    tombonyM = 100L,
                    timestampMillis = yesterdayStart + 10_800_000L,
                    rawSms = "raw"
                ),
                MvolaTransactionEntity(
                    operator = OperatorType.MVOLA,
                    type = TransactionType.RETRAIT,
                    refId = "T1",
                    solde = 600_000L,
                    name = "Anio MVola",
                    phoneNumber = "0342222222",
                    dateText = "08/12/26",
                    timeText = "09:00",
                    amountH = 100_000L,
                    bonusI = 1_000L,
                    fraisJ = 0L,
                    mandefaSyMakaK = 0L,
                    vidinyMakaL = 0L,
                    tombonyM = 1_000L,
                    timestampMillis = todayStart + 3_600_000L,
                    rawSms = "raw"
                )
            )
        )

        val viewModel = CashPointViewModel(repository, nowMillisProvider = { now })
        val collectJob = launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        val metrics = viewModel.uiState.value.metrics
        assertEquals(600_000L, metrics.mvolaLatestSolde)
        assertEquals(300_000L, metrics.orangeLatestSolde)
        assertEquals(200_000L, metrics.airtelLatestSolde)
        assertEquals(1_100_000L, metrics.combinedSoldeToday)
        assertEquals(1_000_000L, metrics.combinedSoldeYesterday)
        assertEquals(100_000L, metrics.soldeDiffVsYesterday)
        assertEquals(10.0, metrics.soldePercentVsYesterday ?: 0.0, 0.001)
        assertEquals("+10%", Formatters.formatSignedPercent(metrics.soldePercentVsYesterday!!))

        // Filter ledger by yesterday's date
        viewModel.setSelectedDateStartMillis(yesterdayStart)
        advanceUntilIdle()
        assertEquals(3, viewModel.uiState.value.filteredTransactions.size)

        // Filter ledger by today's date
        viewModel.setSelectedDateStartMillis(todayStart)
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.filteredTransactions.size)
        assertEquals("T1", viewModel.uiState.value.filteredTransactions.first().refId)

        collectJob.cancel()
    }

    @Test
    fun `viewmodel auto-fixes legacy minus 500 jirama rows and supports J=0 toggle and manual edit`() = runTest {
        val rawSms1 = "Paiement JIRAMA reussi , Numero : 257261226367198 Déc 2026 de 30142.2 Ar Nom: RASOLOARISON . Commision : 354.0Ar. Solde : 1646248.0Ar. TransId : PP261216.1404.C79485."
        val rawSms2 = "Paiement JIRAMA reussi , Numero : 257260826232091 Août 2026 de 45328.7 Ar Nom: M RANDRIANARISOA GIL . Commision : 315.0Ar. Solde : 1600919.0Ar. TransId : PP261216.1405.C79486."

        dao.insertTransactions(
            listOf(
                MvolaTransactionEntity(
                    operator = OperatorType.ORANGE_MONEY,
                    type = TransactionType.FACTURE,
                    refId = "PP261216.1404.C79485",
                    solde = 1_646_248L,
                    name = "JIRAMA • RASOLOARISON",
                    phoneNumber = "257261226367198",
                    dateText = "16/12/26",
                    timeText = "14:04",
                    timestampMillis = 1_797_420_240_000L,
                    amountH = 30_142L,
                    bonusI = 0L,
                    fraisJ = 500L,
                    mandefaSyMakaK = 0L,
                    vidinyMakaL = 0L,
                    tombonyM = -500L,
                    rawSms = rawSms1
                ),
                MvolaTransactionEntity(
                    operator = OperatorType.ORANGE_MONEY,
                    type = TransactionType.FACTURE,
                    refId = "PP261216.1405.C79486",
                    solde = 1_600_919L,
                    name = "JIRAMA • M RANDRIANARISOA GIL",
                    phoneNumber = "257260826232091",
                    dateText = "16/12/26",
                    timeText = "14:05",
                    timestampMillis = 1_797_420_300_000L,
                    amountH = 45_329L,
                    bonusI = 0L,
                    fraisJ = 500L,
                    mandefaSyMakaK = 0L,
                    vidinyMakaL = 0L,
                    tombonyM = -500L,
                    rawSms = rawSms2
                )
            )
        )

        val viewModel = CashPointViewModel(repository)
        val collectJob = launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        // Startup recalculation automatically recovers bonusI from rawSms and applies default K = 600 Ar!
        val afterStartup = dao.getAllTransactionsOnce().associateBy { it.refId }
        assertEquals(354L, afterStartup["PP261216.1404.C79485"]!!.bonusI)
        assertEquals(600L, afterStartup["PP261216.1404.C79485"]!!.mandefaSyMakaK)
        assertEquals(600L - 500L + 354L, afterStartup["PP261216.1404.C79485"]!!.tombonyM)
        assertEquals(315L, afterStartup["PP261216.1405.C79486"]!!.bonusI)
        assertEquals(600L - 500L + 315L, afterStartup["PP261216.1405.C79486"]!!.tombonyM)

        // Manual edit on row 1 sets K = 600, J = 0 -> M = 954 Ar and protects from table updates
        viewModel.updateFactureTransaction(afterStartup["PP261216.1404.C79485"]!!, bonusI = 354L, fraisJ = 0L, saranyK = 600L)
        advanceUntilIdle()
        assertEquals(954L, dao.getAllTransactionsOnce().first { it.refId == "PP261216.1404.C79485" }.tombonyM)

        // Bulk J = 0 Ar updates row 2 to M = 600 - 0 + 315 = 915 Ar
        viewModel.setAllFactureBracketsFraisJ(0L)
        advanceUntilIdle()
        assertEquals(915L, dao.getAllTransactionsOnce().first { it.refId == "PP261216.1405.C79486" }.tombonyM)

        // Bulk K = 0 Ar updates row 2 to M = 0 - 0 + 315 = 315 Ar, row 1 stays protected
        viewModel.setAllFactureBracketsSaranyK(0L)
        advanceUntilIdle()
        assertEquals(315L, dao.getAllTransactionsOnce().first { it.refId == "PP261216.1405.C79486" }.tombonyM)
        assertEquals(600L, dao.getAllTransactionsOnce().first { it.refId == "PP261216.1404.C79485" }.mandefaSyMakaK)

        // Bulk J = 500 Ar and K = 600 Ar updates row 2 back to 415 Ar, while row 1 keeps its manual K=600, J=0
        viewModel.setAllFactureBracketsFraisJ(500L)
        viewModel.setAllFactureBracketsSaranyK(600L)
        advanceUntilIdle()
        val finalMap = dao.getAllTransactionsOnce().associateBy { it.refId }
        assertEquals(600L, finalMap["PP261216.1404.C79485"]!!.mandefaSyMakaK)
        assertEquals(0L, finalMap["PP261216.1404.C79485"]!!.fraisJ)
        assertEquals(954L, finalMap["PP261216.1404.C79485"]!!.tombonyM)
        assertEquals(600L, finalMap["PP261216.1405.C79486"]!!.mandefaSyMakaK)
        assertEquals(500L, finalMap["PP261216.1405.C79486"]!!.fraisJ)
        assertEquals(600L - 500L + 315L, finalMap["PP261216.1405.C79486"]!!.tombonyM)

        collectJob.cancel()
    }

    @Test
    fun `viewmodel auto-repairs stored 2027 MVola rows so they sort with 2026 Airtel rows and show on Androany`() = runTest {
        val now2026 = MvolaSmsParser.parseDateTimeToMillis("27/12/26", "16:00", 0L)
        val mvola2027Ts = MvolaSmsParser.parseDateTimeToMillis("27/12/27", "15:16", 0L)
        val airtel2026Ts = MvolaSmsParser.parseDateTimeToMillis("27/12/26", "15:20", 0L)

        dao.insertTransactions(
            listOf(
                MvolaTransactionEntity(
                    operator = OperatorType.MVOLA,
                    type = TransactionType.RETRAIT,
                    refId = "13433857635",
                    solde = 1_308_832L,
                    name = "Olisoa Elmine",
                    phoneNumber = "0383267012",
                    dateText = "27/12/27",
                    timeText = "15:16",
                    timestampMillis = mvola2027Ts,
                    createdAtMillis = now2026,
                    amountH = 4_300L,
                    bonusI = 58L,
                    fraisJ = 0L,
                    mandefaSyMakaK = 0L,
                    vidinyMakaL = 0L,
                    tombonyM = 58L,
                    rawSms = "4 300 Ar recu de Olisoa Elmine 0383267012 le 27/12/27 a 15:16."
                ),
                MvolaTransactionEntity(
                    operator = OperatorType.AIRTEL_MONEY,
                    type = TransactionType.RETRAIT,
                    refId = "CO261227.1520.A11111",
                    solde = 250_000L,
                    name = "Retrait Airtel",
                    phoneNumber = "0331234567",
                    dateText = "27/12/26",
                    timeText = "15:20",
                    timestampMillis = airtel2026Ts,
                    createdAtMillis = now2026,
                    amountH = 10_000L,
                    bonusI = 100L,
                    fraisJ = 0L,
                    mandefaSyMakaK = 0L,
                    vidinyMakaL = 0L,
                    tombonyM = 100L,
                    rawSms = "Vous avez recu 10000 Ar de *31234567"
                )
            )
        )

        val viewModel = CashPointViewModel(repository, nowMillisProvider = { now2026 })
        val collectJob = launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(2, state.periodTransactions.size)
        // After repair, 15:20 Airtel sits ABOVE 15:16 MVola (both 27/12/26!)
        assertEquals("CO261227.1520.A11111", state.filteredTransactions[0].refId)
        assertEquals("13433857635", state.filteredTransactions[1].refId)
        assertEquals("27/12/26", state.filteredTransactions[1].dateText)
        assertEquals("15:16", state.filteredTransactions[1].timeText)
        assertEquals(1_308_832L, state.metrics.mvolaLatestSolde)

        collectJob.cancel()
    }

    @Test
    fun `viewmodel saves manual transfer and cash transactions with profit calculation and filtering`() = runTest {
        val now = MvolaSmsParser.parseDateTimeToMillis("30/12/26", "04:22", 0L)
        val viewModel = CashPointViewModel(repository, nowMillisProvider = { now })
        val collectJob = launch { viewModel.uiState.collect {} }
        advanceUntilIdle()

        viewModel.addManualTransaction(
            operator = OperatorType.MVOLA,
            type = TransactionType.TRANSFERT_MIVOAKA,
            senderPhone = "0341111111",
            customerInput = "0342222222 RAKOTO",
            amountH = 20_000L,
            bonusI = 200L,
            fraisJ = 500L,
            refId = "",
            timestampMillis = now,
            note = "Vola nampidirina tanana"
        )
        viewModel.addManualTransaction(
            operator = OperatorType.CASH,
            type = TransactionType.DEPOT,
            senderPhone = "",
            customerInput = "BEMA",
            amountH = 10_000L,
            bonusI = 100L,
            fraisJ = 0L,
            refId = "CASH-TEST-1",
            timestampMillis = now + 1_000L,
            note = "Espèces"
        )
        advanceUntilIdle()

        val all = dao.getAllTransactionsOnce()
        assertEquals(2, all.size)

        val transfer = all.first { it.type == TransactionType.TRANSFERT_MIVOAKA }
        assertTrue(transfer.refId.startsWith("MAN-"))
        assertEquals("RAKOTO", transfer.name)
        assertEquals("0342222222", transfer.phoneNumber)
        assertTrue(transfer.rawSms.contains("Mandefa: 0341111111"))
        assertTrue(transfer.rawSms.contains("Fanamarihana: Vola nampidirina tanana"))
        // 20 000 Ar bracket: K=1500, L=550 -> 1500 - 550 - 500 + 200 = 650
        assertEquals(650L, transfer.tombonyM)

        viewModel.setLedgerOperatorFilter(OperatorFilter.CASH)
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.filteredTransactions.size)
        assertEquals("CASH-TEST-1", viewModel.uiState.value.filteredTransactions.first().refId)
        assertEquals(100L, viewModel.uiState.value.filteredTransactions.first().tombonyM)

        // Saving/focusing an Afindra entry clears prior filters and shows it inside Afindra view
        viewModel.focusLedgerOnType(TransactionType.TRANSFERT_MIVOAKA)
        advanceUntilIdle()
        assertEquals(TypeFilter.AFINDRA, viewModel.uiState.value.typeFilter)
        assertEquals(OperatorFilter.ALL, viewModel.uiState.value.ledgerOperatorFilter)
        assertEquals(1, viewModel.uiState.value.filteredTransactions.size)
        assertEquals(TransactionType.TRANSFERT_MIVOAKA, viewModel.uiState.value.filteredTransactions.first().type)

        collectJob.cancel()
    }
}
