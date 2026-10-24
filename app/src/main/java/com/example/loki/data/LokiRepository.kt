package com.example.loki.data

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.example.loki.data.local.CategoryEntity
import com.example.loki.data.local.LokiDatabase
import com.example.loki.data.local.StatementImportEntity
import com.example.loki.data.local.TransactionEntity
import com.example.loki.domain.model.Category
import com.example.loki.domain.model.CategorySummary
import com.example.loki.domain.model.CategoryType
import com.example.loki.domain.model.FinanceOverview
import com.example.loki.domain.model.ImportSummary
import com.example.loki.domain.model.ParsedTransaction
import com.example.loki.domain.model.StatementExtractionResult
import com.example.loki.domain.model.StatementImport
import com.example.loki.domain.model.StatementImportStatus
import com.example.loki.domain.model.TopMerchantResult
import com.example.loki.domain.model.Transaction
import com.example.loki.domain.model.TransactionType
import com.example.loki.worker.StatementImportWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID

interface LokiRepository {
    // Categories
    fun getAllCategories(): Flow<List<Category>>
    fun getCategoriesByType(type: CategoryType): Flow<List<Category>>
    suspend fun getCategoryById(id: Long): Category?
    suspend fun insertCategory(category: Category): Long
    suspend fun updateCategory(category: Category)
    suspend fun deleteCategory(category: Category)
    suspend fun reorderCategories(type: CategoryType, fromIndex: Int, toIndex: Int)
    suspend fun resetToDefaultCategories()

    // Transactions
    fun getAllTransactions(): Flow<List<Transaction>>
    fun getTransactionsInRange(startDate: Long, endDate: Long): Flow<List<Transaction>>
    fun getTransactionsByCategory(categoryId: Long): Flow<List<Transaction>>
    fun getTransactionsByStatementId(statementId: String): Flow<List<Transaction>>
    suspend fun getTransactionById(id: Long): Transaction?
    suspend fun insertTransaction(transaction: Transaction): Long
    suspend fun insertTransactions(transactions: List<Transaction>): List<Long>
    suspend fun updateTransaction(transaction: Transaction)
    suspend fun deleteTransaction(transaction: Transaction)
    suspend fun deleteTransactionById(id: Long)
    suspend fun deleteAllTransactions()
    suspend fun deleteAllData()
    suspend fun findPotentialDuplicate(dateMillis: Long, amountPaise: Long, description: String): Transaction?

    // Statement Imports
    fun getAllStatementImports(): Flow<List<StatementImport>>
    suspend fun getStatementImportById(id: String): StatementImport?
    suspend fun insertStatementImport(importItem: StatementImport)
    suspend fun updateStatementImport(importItem: StatementImport)
    suspend fun deleteStatementImportById(id: String)

    // Analytics
    suspend fun getFinanceOverview(): FinanceOverview
    suspend fun getFinanceOverviewInRange(start: Long, end: Long): FinanceOverview
    suspend fun getCategoryBreakdownInRange(start: Long, end: Long): List<CategorySummary>
    suspend fun getMonthlyExpenseTrend(): List<Pair<String, Double>>
    suspend fun getTopMerchants(limit: Int): List<TopMerchantResult>
    suspend fun getLargestExpenses(limit: Int): List<Transaction>

    // Statement Import Flow
    suspend fun importStatement(uri: Uri): StatementExtractionResult
    suspend fun importTransactionsFromPreview(
        transactions: List<Transaction>,
        statementImport: StatementImport
    ): ImportSummary
    suspend fun markStatementImportCompleted(statementId: String, transactionCount: Int)
    suspend fun markStatementImportFailed(statementId: String)
    fun enqueueStatementImportWorker(statementId: String)
}

class DefaultLokiRepository(
    private val context: Context,
    private val database: LokiDatabase
) : LokiRepository {

    private val categoryDao = database.categoryDao()
    private val transactionDao = database.transactionDao()
    private val statementImportDao = database.statementImportDao()

    // ==================== CATEGORIES ====================

    override fun getAllCategories(): Flow<List<Category>> {
        return categoryDao.getAllCategories().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun getCategoriesByType(type: CategoryType): Flow<List<Category>> {
        return categoryDao.getCategoriesByType(type).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun getCategoryById(id: Long): Category? {
        return withContext(Dispatchers.IO) {
            categoryDao.getCategoryById(id)?.toDomain()
        }
    }

    override suspend fun insertCategory(category: Category): Long {
        return withContext(Dispatchers.IO) {
            categoryDao.insertCategory(CategoryEntity.fromDomain(category))
        }
    }

    override suspend fun updateCategory(category: Category) {
        withContext(Dispatchers.IO) {
            categoryDao.updateCategory(CategoryEntity.fromDomain(category))
        }
    }

    override suspend fun deleteCategory(category: Category) {
        withContext(Dispatchers.IO) {
            categoryDao.deleteCategory(CategoryEntity.fromDomain(category))
        }
    }

    override suspend fun reorderCategories(type: CategoryType, fromIndex: Int, toIndex: Int) {
        withContext(Dispatchers.IO) {
            database.withTransaction {
                val categories = categoryDao.getCategoriesByTypeList(type)
                if (fromIndex < 0 || fromIndex >= categories.size || toIndex < 0 || toIndex >= categories.size) return@withTransaction

                val movedCategory = categories[fromIndex]
                val mutableList = categories.toMutableList()
                mutableList.removeAt(fromIndex)
                mutableList.add(toIndex, movedCategory)

                // Update displayOrder for all affected categories
                for (i in 0 until mutableList.size) {
                    val cat = mutableList[i]
                    val newOrder = (i + 1).toLong()
                    if (cat.displayOrder != newOrder) {
                        val updatedCat = Category.create(
                            name = cat.name,
                            color = cat.color,
                            icon = cat.icon,
                            type = cat.type,
                            displayOrder = newOrder,
                            isSystem = cat.isSystem,
                            createdAtMillis = cat.createdAtMillis,
                            id = cat.id
                        )
                        val entity = CategoryEntity.fromDomain(updatedCat)
                        categoryDao.updateCategory(entity)
                    }
                }
            }
        }
    }

    override suspend fun resetToDefaultCategories() {
        withContext(Dispatchers.IO) {
            database.withTransaction {
                // Delete all non-system categories
                val allCategories = categoryDao.getAllCategoriesList()
                for (cat in allCategories) {
                    if (!cat.isSystem) {
                        categoryDao.deleteCategory(cat)
                    }
                }
                // Re-insert default categories (they have fixed IDs, so INSERT OR IGNORE works)
                val defaults = Category.defaultCategories()
                for (cat in defaults) {
                    categoryDao.insertCategory(CategoryEntity.fromDomain(cat))
                }
            }
        }
    }

    // ==================== TRANSACTIONS ====================

    override fun getAllTransactions(): Flow<List<Transaction>> {
        return transactionDao.getAllTransactions().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun getTransactionsInRange(startDate: Long, endDate: Long): Flow<List<Transaction>> {
        return transactionDao.getTransactionsInRange(startDate, endDate).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun getTransactionsByCategory(categoryId: Long): Flow<List<Transaction>> {
        return transactionDao.getTransactionsByCategory(categoryId).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun getTransactionsByStatementId(statementId: String): Flow<List<Transaction>> {
        return transactionDao.getTransactionsByStatementId(statementId).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun getTransactionById(id: Long): Transaction? {
        return withContext(Dispatchers.IO) {
            transactionDao.getTransactionById(id)?.toDomain()
        }
    }

    override suspend fun insertTransaction(transaction: Transaction): Long {
        return withContext(Dispatchers.IO) {
            transactionDao.insertTransaction(TransactionEntity.fromDomain(transaction))
        }
    }

    override suspend fun insertTransactions(transactions: List<Transaction>): List<Long> {
        return withContext(Dispatchers.IO) {
            transactionDao.insertTransactions(transactions.map { TransactionEntity.fromDomain(it) })
        }
    }

    override suspend fun updateTransaction(transaction: Transaction) {
        withContext(Dispatchers.IO) {
            transactionDao.updateTransaction(TransactionEntity.fromDomain(transaction))
        }
    }

    override suspend fun deleteTransaction(transaction: Transaction) {
        withContext(Dispatchers.IO) {
            transactionDao.deleteTransaction(TransactionEntity.fromDomain(transaction))
        }
    }

    override suspend fun deleteTransactionById(id: Long) {
        withContext(Dispatchers.IO) {
            transactionDao.deleteTransactionById(id)
        }
    }

    override suspend fun deleteAllTransactions() {
        withContext(Dispatchers.IO) {
            transactionDao.deleteAllTransactions()
            statementImportDao.deleteAllStatementImports()
        }
    }

    override suspend fun deleteAllData() {
        withContext(Dispatchers.IO) {
            transactionDao.deleteAllTransactions()
            statementImportDao.deleteAllStatementImports()
            resetToDefaultCategories()
        }
    }

    override suspend fun findPotentialDuplicate(dateMillis: Long, amountPaise: Long, description: String): Transaction? {
        return withContext(Dispatchers.IO) {
            transactionDao.findPotentialDuplicate(dateMillis, amountPaise, description)?.toDomain()
        }
    }

    // ==================== STATEMENT IMPORTS ====================

    override fun getAllStatementImports(): Flow<List<StatementImport>> {
        return statementImportDao.getAllStatementImports().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun getStatementImportById(id: String): StatementImport? {
        return withContext(Dispatchers.IO) {
            statementImportDao.getStatementImportById(id)?.toDomain()
        }
    }

    override suspend fun insertStatementImport(importItem: StatementImport) {
        withContext(Dispatchers.IO) {
            statementImportDao.insertStatementImport(StatementImportEntity.fromDomain(importItem))
        }
    }

    override suspend fun updateStatementImport(importItem: StatementImport) {
        withContext(Dispatchers.IO) {
            statementImportDao.updateStatementImport(StatementImportEntity.fromDomain(importItem))
        }
    }

    override suspend fun deleteStatementImportById(id: String) {
        withContext(Dispatchers.IO) {
            statementImportDao.deleteStatementImportById(id)
        }
    }

    // ==================== ANALYTICS ====================

    override suspend fun getFinanceOverview(): FinanceOverview {
        val cal = Calendar.getInstance()
        val end = cal.timeInMillis
        cal.add(Calendar.MONTH, -1)
        val start = cal.timeInMillis
        return getFinanceOverviewInRange(start, end)
    }

    override suspend fun getFinanceOverviewInRange(start: Long, end: Long): FinanceOverview {
        return withContext(Dispatchers.IO) {
            val totalExpensePaise = transactionDao.getTotalExpenseInRange(start, end) ?: 0L
            val totalIncomePaise = transactionDao.getTotalIncomeInRange(start, end) ?: 0L
            val allTxs = transactionDao.getTransactionsInRangeList(start, end)

            val categoryBreakdown = mutableMapOf<Long, Double>()
            var expenseCount = 0
            var incomeCount = 0

            for (tx in allTxs) {
                if (tx.type == TransactionType.EXPENSE) {
                    expenseCount++
                    val amt = tx.amountPaise / 100.0
                    categoryBreakdown[tx.categoryId] = (categoryBreakdown[tx.categoryId] ?: 0.0) + amt
                } else {
                    incomeCount++
                }
            }

            val totalExpense = totalExpensePaise / 100.0
            val totalIncome = totalIncomePaise / 100.0
            val netCashFlow = totalIncome - totalExpense

            val monthsDiff = maxOf(1, (end - start) / (30L * 24 * 60 * 60 * 1000))
            val monthlyAvgExpense = totalExpense / monthsDiff
            val monthlyAvgIncome = totalIncome / monthsDiff

            FinanceOverview(
                totalIncome = totalIncome,
                totalExpense = totalExpense,
                netCashFlow = netCashFlow,
                monthlyAvgExpense = monthlyAvgExpense,
                monthlyAvgIncome = monthlyAvgIncome,
                categoryBreakdown = categoryBreakdown,
                transactionCount = allTxs.size
            )
        }
    }

    override suspend fun getCategoryBreakdownInRange(start: Long, end: Long): List<CategorySummary> {
        return withContext(Dispatchers.IO) {
            val results = transactionDao.getCategoryBreakdownInRange(start, end)
            val totalExpensePaise = results.sumOf { it.totalPaise }
            val totalExpense = totalExpensePaise / 100.0

            val categoriesMap = mutableMapOf<Long, Category>()
            val allCategories = categoryDao.getAllCategoriesList()
            for (cat in allCategories) {
                categoriesMap[cat.id] = cat.toDomain()
            }

            results.map { result ->
                val category = categoriesMap[result.categoryId] ?: Category.create(
                    name = "Unknown",
                    color = 0xFF9E9E9E.toInt(),
                    icon = "category",
                    type = CategoryType.EXPENSE,
                    displayOrder = 99L,
                    isSystem = true,
                    createdAtMillis = System.currentTimeMillis(),
                    id = result.categoryId
                )
                val amount = result.totalPaise / 100.0
                val percentage = if (totalExpense > 0) (amount / totalExpense) * 100 else 0.0
                CategorySummary(
                    category = category,
                    totalAmount = amount,
                    transactionCount = result.count,
                    percentage = percentage
                )
            }
        }
    }

    override suspend fun getMonthlyExpenseTrend(): List<Pair<String, Double>> {
        return withContext(Dispatchers.IO) {
            transactionDao.getMonthlyExpenseTrend().map { result ->
                Pair(result.month, result.totalPaise / 100.0)
            }
        }
    }

    override suspend fun getTopMerchants(limit: Int): List<TopMerchantResult> {
        return withContext(Dispatchers.IO) {
            transactionDao.getTopMerchants().take(limit).map { result ->
                TopMerchantResult(
                    description = result.description,
                    totalPaise = result.totalPaise,
                    count = result.count
                )
            }
        }
    }

    override suspend fun getLargestExpenses(limit: Int): List<Transaction> {
        return withContext(Dispatchers.IO) {
            transactionDao.getLargestExpenses().take(limit).map { it.toDomain() }
        }
    }

    // ==================== STATEMENT IMPORT FLOW ====================

    override suspend fun importStatement(uri: Uri): StatementExtractionResult {
        return withContext(Dispatchers.IO) {
            throw UnsupportedOperationException("Use StatementImportWorker for background processing")
        }
    }

    override suspend fun importTransactionsFromPreview(
        transactions: List<Transaction>,
        statementImport: StatementImport
    ): ImportSummary {
        return withContext(Dispatchers.IO) {
            var imported = 0
            var duplicateCount = 0
            var failedCount = 0

            database.withTransaction {
                for (tx in transactions) {
                    val duplicate = transactionDao.findPotentialDuplicate(tx.dateMillis, tx.amountPaise, tx.description)
                    if (duplicate == null) {
                        transactionDao.insertTransaction(TransactionEntity.fromDomain(tx))
                        imported++
                    } else {
                        duplicateCount++
                    }
                }
                statementImportDao.updateStatus(statementImport.id, StatementImportStatus.COMPLETED)
            }
            ImportSummary(imported, duplicateCount, failedCount, statementImport.id)
        }
    }

    override suspend fun markStatementImportCompleted(statementId: String, transactionCount: Int) {
        withContext(Dispatchers.IO) {
            statementImportDao.updateStatus(statementId, StatementImportStatus.COMPLETED)
        }
    }

    override suspend fun markStatementImportFailed(statementId: String) {
        withContext(Dispatchers.IO) {
            statementImportDao.updateStatus(statementId, StatementImportStatus.FAILED)
        }
    }

    override fun enqueueStatementImportWorker(statementId: String) {
        val workRequest = OneTimeWorkRequestBuilder<StatementImportWorker>()
            .setInputData(workDataOf(StatementImportWorker.KEY_STATEMENT_ID to statementId))
            .build()
        WorkManager.getInstance(context).enqueue(workRequest)
    }
}

// Factory for ViewModel injection - moved to separate file to avoid circular dependency
// See DefaultLokiRepositoryFactory.kt