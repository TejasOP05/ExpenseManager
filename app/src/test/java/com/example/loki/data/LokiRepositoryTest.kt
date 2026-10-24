package com.example.loki.data

import android.content.Context
import com.example.loki.data.local.CategoryDao
import com.example.loki.data.local.CategoryEntity
import com.example.loki.data.local.LokiDatabase
import com.example.loki.data.local.StatementImportDao
import com.example.loki.data.local.TransactionDao
import com.example.loki.data.local.TransactionEntity
import com.example.loki.domain.model.CategoryType
import com.example.loki.domain.model.TransactionType
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class LokiRepositoryTest {

    private lateinit var context: Context
    private lateinit var database: LokiDatabase
    private lateinit var categoryDao: CategoryDao
    private lateinit var transactionDao: TransactionDao
    private lateinit var statementImportDao: StatementImportDao
    private lateinit var repository: DefaultLokiRepository

    @Before
    fun setup() {
        context = mockk(relaxed = true)
        database = mockk(relaxed = true)
        categoryDao = mockk(relaxed = true)
        transactionDao = mockk(relaxed = true)
        statementImportDao = mockk(relaxed = true)

        every { database.categoryDao() } returns categoryDao
        every { database.transactionDao() } returns transactionDao
        every { database.statementImportDao() } returns statementImportDao

        repository = DefaultLokiRepository(context, database)
    }

    @Test
    fun getAllCategories_returnsMappedCategories() = runTest {
        val entities = listOf(
            CategoryEntity(
                id = 1L,
                name = "Food",
                color = 0xFF26A69A.toInt(),
                icon = "restaurant",
                type = CategoryType.EXPENSE,
                displayOrder = 1L,
                isSystem = true,
                createdAtMillis = 1000L
            )
        )
        every { categoryDao.getAllCategories() } returns flowOf(entities)

        val categories = repository.getAllCategories().first()

        assertEquals(1, categories.size)
        assertEquals("Food", categories[0].name)
    }

    @Test
    fun getAllTransactions_returnsMappedTransactions() = runTest {
        val entities = listOf(
            TransactionEntity(
                id = 1L,
                dateMillis = 1000L,
                description = "Lunch",
                amountPaise = 25000L,
                type = TransactionType.EXPENSE,
                categoryId = 1L,
                source = "manual",
                createdAtMillis = 1000L
            )
        )
        every { transactionDao.getAllTransactions() } returns flowOf(entities)

        val transactions = repository.getAllTransactions().first()

        assertEquals(1, transactions.size)
        assertEquals("Lunch", transactions[0].description)
        assertEquals(250.0, transactions[0].amount, 0.001)
    }
}
