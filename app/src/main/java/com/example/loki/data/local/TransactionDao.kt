package com.example.loki.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
@JvmSuppressWildcards
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY dateMillis DESC")
    fun getAllTransactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY dateMillis DESC")
    suspend fun getAllTransactionsList(): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE dateMillis >= :startDate AND dateMillis <= :endDate ORDER BY dateMillis DESC")
    fun getTransactionsInRange(startDate: Long, endDate: Long): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE dateMillis >= :startDate AND dateMillis <= :endDate ORDER BY dateMillis DESC")
    suspend fun getTransactionsInRangeList(startDate: Long, endDate: Long): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE categoryId = :categoryId ORDER BY dateMillis DESC")
    fun getTransactionsByCategory(categoryId: Long): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE statementId = :statementId ORDER BY dateMillis DESC")
    fun getTransactionsByStatementId(statementId: String): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE importReference = :reference LIMIT 1")
    suspend fun getTransactionByImportReference(reference: String): TransactionEntity?

    @Query("SELECT * FROM transactions WHERE dateMillis = :dateMillis AND amountPaise = :amountPaise AND description = :description LIMIT 1")
    suspend fun findPotentialDuplicate(dateMillis: Long, amountPaise: Long, description: String): TransactionEntity?

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun getTransactionById(id: Long): TransactionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: TransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactions(transactions: List<TransactionEntity>): List<Long>

    @Update
    suspend fun updateTransaction(transaction: TransactionEntity): Int

    @Delete
    suspend fun deleteTransaction(transaction: TransactionEntity): Int

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteTransactionById(id: Long): Int

    @Query("DELETE FROM transactions")
    suspend fun deleteAllTransactions(): Int

    // Aggregation queries for analysis
    @Query("SELECT SUM(amountPaise) FROM transactions WHERE type = 'EXPENSE' AND dateMillis >= :start AND dateMillis <= :end")
    suspend fun getTotalExpenseInRange(start: Long, end: Long): Long?

    @Query("SELECT SUM(amountPaise) FROM transactions WHERE type = 'INCOME' AND dateMillis >= :start AND dateMillis <= :end")
    suspend fun getTotalIncomeInRange(start: Long, end: Long): Long?

    @Query("SELECT categoryId, SUM(amountPaise) as totalPaise, COUNT(*) as count FROM transactions WHERE type = 'EXPENSE' AND dateMillis >= :start AND dateMillis <= :end GROUP BY categoryId ORDER BY totalPaise DESC")
    suspend fun getCategoryBreakdownInRange(start: Long, end: Long): List<CategoryBreakdownResult>

    @Query("SELECT strftime('%Y-%m', dateMillis / 1000, 'unixepoch') as month, SUM(amountPaise) as totalPaise FROM transactions WHERE type = 'EXPENSE' GROUP BY month ORDER BY month DESC LIMIT 12")
    suspend fun getMonthlyExpenseTrend(): List<MonthlyTrendResult>

    @Query("SELECT description, SUM(amountPaise) as totalPaise, COUNT(*) as count FROM transactions WHERE type = 'EXPENSE' GROUP BY description ORDER BY totalPaise DESC LIMIT 10")
    suspend fun getTopMerchants(): List<TopMerchantResult>

    @Query("SELECT * FROM transactions WHERE type = 'EXPENSE' ORDER BY amountPaise DESC LIMIT 10")
    suspend fun getLargestExpenses(): List<TransactionEntity>
}

data class CategoryBreakdownResult(
    val categoryId: Long,
    val totalPaise: Long,
    val count: Int
)

data class MonthlyTrendResult(
    val month: String, // YYYY-MM
    val totalPaise: Long
)

data class TopMerchantResult(
    val description: String,
    val totalPaise: Long,
    val count: Int
)