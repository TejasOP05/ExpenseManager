package com.example.loki.domain.model

import androidx.annotation.ColorInt

// ============================================================================
// CATEGORY MODEL (User-configurable)
// ============================================================================

enum class CategoryType {
    EXPENSE, INCOME
}

class Category(
    val name: String,
    @param:ColorInt val color: Int,
    val icon: String,
    val type: CategoryType,
    val displayOrder: Long,
    val isSystem: Boolean,
    val createdAtMillis: Long,
    val id: Long
) {
    companion object {
        @JvmStatic
        fun create(
            name: String,
            color: Int,
            icon: String,
            type: CategoryType,
            displayOrder: Long,
            isSystem: Boolean,
            createdAtMillis: Long,
            id: Long
        ): Category = Category(name, color, icon, type, displayOrder, isSystem, createdAtMillis, id)

        // Default starter categories - 8 expense + 8 income
        fun defaultCategories(): List<Category> {
            val now = System.currentTimeMillis()
            return listOf(
                // Expense categories
                create(name = "Food & Dining", color = 0xFF26A69A.toInt(), icon = "restaurant", type = CategoryType.EXPENSE, displayOrder = 1L, isSystem = true, createdAtMillis = now, id = 1L),
                create(name = "Shopping", color = 0xFF7E57C2.toInt(), icon = "shopping_cart", type = CategoryType.EXPENSE, displayOrder = 2L, isSystem = true, createdAtMillis = now, id = 2L),
                create(name = "Groceries", color = 0xFF66BB6A.toInt(), icon = "shopping_cart", type = CategoryType.EXPENSE, displayOrder = 3L, isSystem = true, createdAtMillis = now, id = 7L),
                create(name = "Transport", color = 0xFFEF6C00.toInt(), icon = "directions_car", type = CategoryType.EXPENSE, displayOrder = 4L, isSystem = true, createdAtMillis = now, id = 3L),
                create(name = "Bills & Utilities", color = 0xFFEC407A.toInt(), icon = "receipt_long", type = CategoryType.EXPENSE, displayOrder = 5L, isSystem = true, createdAtMillis = now, id = 4L),
                create(name = "Entertainment", color = 0xFFAB47BC.toInt(), icon = "star", type = CategoryType.EXPENSE, displayOrder = 6L, isSystem = true, createdAtMillis = now, id = 8L),
                create(name = "Health", color = 0xFF42A5F5.toInt(), icon = "local_hospital", type = CategoryType.EXPENSE, displayOrder = 7L, isSystem = true, createdAtMillis = now, id = 5L),
                create(name = "Unknown", color = 0xFF9E9E9E.toInt(), icon = "category", type = CategoryType.EXPENSE, displayOrder = 8L, isSystem = true, createdAtMillis = now, id = 6L),
                // Income categories (mirrored)
                create(name = "Salary", color = 0xFF26A69A.toInt(), icon = "account_balance", type = CategoryType.INCOME, displayOrder = 1L, isSystem = true, createdAtMillis = now, id = 101L),
                create(name = "Freelance", color = 0xFF7E57C2.toInt(), icon = "laptop", type = CategoryType.INCOME, displayOrder = 2L, isSystem = true, createdAtMillis = now, id = 102L),
                create(name = "Investments", color = 0xFFEF6C00.toInt(), icon = "trending_up", type = CategoryType.INCOME, displayOrder = 3L, isSystem = true, createdAtMillis = now, id = 103L),
                create(name = "Rental Income", color = 0xFF66BB6A.toInt(), icon = "savings", type = CategoryType.INCOME, displayOrder = 4L, isSystem = true, createdAtMillis = now, id = 107L),
                create(name = "Gifts", color = 0xFFEC407A.toInt(), icon = "card_giftcard", type = CategoryType.INCOME, displayOrder = 5L, isSystem = true, createdAtMillis = now, id = 104L),
                create(name = "Refunds", color = 0xFF42A5F5.toInt(), icon = "assignment_return", type = CategoryType.INCOME, displayOrder = 6L, isSystem = true, createdAtMillis = now, id = 105L),
                create(name = "Cashback & Rewards", color = 0xFFAB47BC.toInt(), icon = "card_giftcard", type = CategoryType.INCOME, displayOrder = 7L, isSystem = true, createdAtMillis = now, id = 108L),
                create(name = "Unknown", color = 0xFF9E9E9E.toInt(), icon = "category", type = CategoryType.INCOME, displayOrder = 8L, isSystem = true, createdAtMillis = now, id = 106L),
            )
        }
    }
}

// ============================================================================
// TRANSACTION MODEL
// ============================================================================

enum class TransactionType {
    INCOME, EXPENSE
}

data class Transaction(
    val id: Long = 0,
    val dateMillis: Long,
    val description: String,
    val amountPaise: Long,
    val type: TransactionType,
    val categoryId: Long,
    val merchant: String? = null,
    val referenceNumber: String? = null,
    val balanceAfterPaise: Long? = null,
    val accountLabel: String? = null,
    val source: String = "manual",
    val importReference: String? = null,
    val statementId: String? = null,
    val isUserEdited: Boolean = false,
    val confidenceScore: Float = 1.0f,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val amount: Double get() = amountPaise / 100.0
    val isExpense: Boolean get() = type == TransactionType.EXPENSE
}

// ============================================================================
// STATEMENT IMPORT MODEL
// ============================================================================

enum class StatementImportStatus {
    PENDING_REVIEW,
    COMPLETED,
    FAILED
}

data class StatementImport(
    val id: String,
    val fileName: String,
    val filePath: String,
    val statementPeriodStart: Long,
    val statementPeriodEnd: Long,
    val bankName: String? = null,
    val totalTransactions: Int = 0,
    val importedAtMillis: Long = System.currentTimeMillis(),
    val status: StatementImportStatus = StatementImportStatus.PENDING_REVIEW,
    val extractedTextPath: String? = null
)

// ============================================================================
// UI STATE MODELS
// ============================================================================

data class FinanceOverview(
    val totalIncome: Double = 0.0,
    val totalExpense: Double = 0.0,
    val netCashFlow: Double = 0.0,
    val monthlyAvgExpense: Double = 0.0,
    val monthlyAvgIncome: Double = 0.0,
    val categoryBreakdown: Map<Long, Double> = emptyMap(),
    val transactionCount: Int = 0
)

data class StatementPreview(
    val statementImport: StatementImport,
    val transactions: List<Transaction>,
    val duplicateCount: Int,
    val warnings: List<String>
)

data class ImportSummary(
    val importedCount: Int,
    val duplicateCount: Int,
    val failedCount: Int,
    val statementId: String
)

data class CategorySummary(
    val category: Category,
    val totalAmount: Double,
    val transactionCount: Int,
    val percentage: Double
)

// ============================================================================
// STATEMENT EXTRACTION RESULT
// ============================================================================

data class StatementExtractionResult(
    val transactions: List<Transaction>,
    val statementPeriodStart: Long,
    val statementPeriodEnd: Long,
    val bankName: String? = null,
    val rawExtractedText: String? = null,
    val warnings: List<String> = emptyList(),
    val openingBalance: Double? = null,
    val closingBalance: Double? = null,
    val totalDebits: Double? = null,
    val totalCredits: Double? = null,
    val expectedTransactionCount: Int? = null,
    val isReconciled: Boolean = true,
    val validationSummary: String? = null
)

data class ParsedTransaction(
    val srNo: Int?,
    val dateMillis: Long,
    val particulars: String,
    val chequeReferenceNo: String?,
    val debit: Double,
    val credit: Double,
    val balance: Double?,
    val channel: String?,
    val lineEndIndex: Int = 0
) {
    val isExpense: Boolean get() = debit > 0
    val amount: Double get() = if (isExpense) debit else credit
    val amountPaise: Long get() = kotlin.math.round(amount * 100.0).toLong()
    val type: TransactionType get() = if (isExpense) TransactionType.EXPENSE else TransactionType.INCOME
}

// Normalization result for merchant normalization
data class NormalizationResult(
    val originalDescription: String,
    val normalizedMerchant: String?,
    val suggestedCategory: Category
)

data class TopMerchantResult(
    val description: String,
    val totalPaise: Long,
    val count: Int
)