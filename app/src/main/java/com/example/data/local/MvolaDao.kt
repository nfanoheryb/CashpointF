package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MvolaDao {
    @Query("SELECT * FROM mvola_transactions ORDER BY timestampMillis DESC, id DESC")
    fun observeAllTransactions(): Flow<List<MvolaTransactionEntity>>

    @Query("SELECT * FROM mvola_transactions ORDER BY timestampMillis DESC, id DESC")
    suspend fun getAllTransactionsOnce(): List<MvolaTransactionEntity>

    @Query("SELECT * FROM mvola_transactions WHERE type = :type ORDER BY timestampMillis DESC, id DESC")
    suspend fun getTransactionsByTypeOnce(type: TransactionType): List<MvolaTransactionEntity>

    @Query("SELECT * FROM mvola_transactions WHERE timestampMillis > :cutoffMillis")
    suspend fun getTransactionsAfterOnce(cutoffMillis: Long): List<MvolaTransactionEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTransaction(transaction: MvolaTransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTransactions(transactions: List<MvolaTransactionEntity>): List<Long>

    @Update
    suspend fun updateTransaction(transaction: MvolaTransactionEntity)

    @Update
    suspend fun updateTransactions(transactions: List<MvolaTransactionEntity>)

    @Query("DELETE FROM mvola_transactions WHERE id = :id")
    suspend fun deleteTransactionById(id: Long)

    @Query("SELECT * FROM fee_brackets ORDER BY minAmount ASC")
    fun observeFeeBrackets(): Flow<List<FeeBracketEntity>>

    @Query("SELECT * FROM fee_brackets ORDER BY minAmount ASC")
    suspend fun getFeeBracketsOnce(): List<FeeBracketEntity>

    @Query("SELECT COUNT(*) FROM fee_brackets")
    suspend fun countFeeBrackets(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFeeBracket(bracket: FeeBracketEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFeeBrackets(brackets: List<FeeBracketEntity>)

    @Update
    suspend fun updateFeeBracket(bracket: FeeBracketEntity)

    @Query("DELETE FROM fee_brackets WHERE id = :id")
    suspend fun deleteFeeBracketById(id: Long)

    @Query("DELETE FROM fee_brackets")
    suspend fun deleteAllFeeBrackets()

    @Query("SELECT * FROM facture_brackets ORDER BY minAmount ASC, maxAmount ASC")
    fun observeFactureBrackets(): Flow<List<FactureBracketEntity>>

    @Query("SELECT * FROM facture_brackets ORDER BY minAmount ASC, maxAmount ASC")
    suspend fun getFactureBracketsOnce(): List<FactureBracketEntity>

    @Query("SELECT COUNT(*) FROM facture_brackets")
    suspend fun countFactureBrackets(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFactureBracket(bracket: FactureBracketEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFactureBrackets(brackets: List<FactureBracketEntity>)

    @Update
    suspend fun updateFactureBracket(bracket: FactureBracketEntity)

    @Query("DELETE FROM facture_brackets WHERE id = :id")
    suspend fun deleteFactureBracketById(id: Long)

    @Query("DELETE FROM facture_brackets")
    suspend fun deleteAllFactureBrackets()
}
