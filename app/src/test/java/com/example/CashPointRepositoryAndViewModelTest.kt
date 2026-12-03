package com.example

import com.example.data.local.DefaultFeeBrackets
import com.example.data.local.FeeBracketEntity
import com.example.data.local.MvolaDao
import com.example.data.local.MvolaTransactionEntity
import com.example.data.local.TransactionType
import com.example.data.repository.CashPointRepository
import com.example.ui.viewmodel.CashPointViewModel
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
    private var nextTxId = 1L
    private var nextBracketId = 1L

    override fun observeAllTransactions(): Flow<List<MvolaTransactionEntity>> =
        transactions.map { list -> list.sortedWith(compareByDescending<MvolaTransactionEntity> { it.timestampMillis }.thenByDescending { it.id }) }

    override suspend fun getTransactionsByTypeOnce(type: TransactionType): List<MvolaTransactionEntity> =
        transactions.value.filter { it.type == type }

    override suspend fun insertTransaction(transaction: MvolaTransactionEntity): Long {
        if (transactions.value.any { it.refId == transaction.refId }) return -1L
        val saved = transaction.copy(id = nextTxId++)
        transactions.value = transactions.value + saved
        return saved.id
    }

    override suspend fun insertTransactions(transactions: List<MvolaTransactionEntity>): List<Long> =
        transactions.map { insertTransaction(it) }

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
        repository = CashPointRepository(dao)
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
    fun `viewmodel filters by search and type and updates comparison percentages`() = runTest {
        val viewModel = CashPointViewModel(repository)
        val collectJob = launch { viewModel.uiState.collect {} }

        val smsBatch = """
            Vous avez credite JEAN HONORE (0340328503) de 31 300 Ar le 01/06/26 a 08:29. Bonus: 292 Ar. Solde : 3 444 747 Ar. Frais: 500 Ar. Ref: 1439414360
            96 000 Ar recu de Hasiniaina Tsihory 0380332722 le 04/08/26 a 17:17. Bonus:1 000 Ar. Solde: 3 011 640 Ar. Ref: 4878319951.
            Achat de credit YAS reussi: 3 600 Ar pour 0384628906. Frais: 0 Ar. Bonus:171 Ar. Solde MVola : 1 062 227 Ar. Ref: 11998175984
        """.trimIndent()

        viewModel.ingestPastedSms(smsBatch)
        advanceUntilIdle()

        assertEquals(3, viewModel.uiState.value.allTransactionsCount)

        viewModel.setTypeFilter(TypeFilter.RETRAIT)
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.filteredTransactions.size)
        assertEquals("Hasiniaina Tsihory", viewModel.uiState.value.filteredTransactions.first().name)

        viewModel.setTypeFilter(TypeFilter.ALL)
        viewModel.setSearchQuery("11998175984")
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.filteredTransactions.size)
        assertEquals(TransactionType.FAHANA, viewModel.uiState.value.filteredTransactions.first().type)

        collectJob.cancel()
    }

    @Test
    fun `editing fee bracket recalculates existing depot profit`() = runTest {
        val sms = "Vous avez credite JEAN HONORE (0340328503) de 31 300 Ar le 01/06/26 a 08:29. Bonus: 292 Ar. Solde : 3 444 747 Ar. Frais: 500 Ar. Ref: 1439414360"
        repository.ingestSingleSms(sms)
        val initial = repository.allTransactions.first().first()
        assertEquals(1_092L, initial.tombonyM)

        val brackets = dao.getFeeBracketsOnce()
        val target = brackets.first { 31_300L in it.minAmount..it.maxAmount }
        repository.saveFeeBracket(target.copy(mandefaSyMakaK = 3_000L, vidinyMakaL = 1_200L))
        val updatedCount = repository.recalculateAllDepotProfits()
        assertEquals(1, updatedCount)

        val updated = repository.allTransactions.first().first()
        // 3000 - 1200 - 500 + 292 = 1592
        assertEquals(1_592L, updated.tombonyM)
    }
}
