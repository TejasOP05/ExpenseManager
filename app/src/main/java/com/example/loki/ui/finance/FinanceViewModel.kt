package com.example.loki.ui.finance

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.loki.data.LokiRepository
import com.example.loki.domain.finance.BankOfMaharashtraParser
import com.example.loki.domain.finance.MerchantNormalizer
import com.example.loki.domain.model.Category
import com.example.loki.domain.model.CategoryType
import com.example.loki.domain.model.ImportSummary
import com.example.loki.domain.model.StatementExtractionResult
import com.example.loki.domain.model.StatementImport
import com.example.loki.domain.model.StatementImportStatus
import com.example.loki.domain.model.Transaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class FinanceViewModel(
    private val repository: LokiRepository,
    private val context: Context
) : ViewModel() {

    // UI State
    private val _importState = MutableStateFlow<ImportState>(ImportState.Idle)
    val importState: StateFlow<ImportState> = _importState.asStateFlow()

    private val _previewResult = MutableStateFlow<PreviewResult?>(null)
    val previewResult: StateFlow<PreviewResult?> = _previewResult.asStateFlow()

    private val _categorizationQueue = MutableStateFlow<List<Transaction>>(emptyList())
    val categorizationQueue: StateFlow<List<Transaction>> = _categorizationQueue.asStateFlow()

    private val _currentCategorizingIndex = MutableStateFlow(0)
    val currentCategorizingIndex: StateFlow<Int> = _currentCategorizingIndex.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _recentStatementImports = MutableStateFlow<List<StatementImport>>(emptyList())
    val recentStatementImports: StateFlow<List<StatementImport>> = _recentStatementImports.asStateFlow()

    init {
        loadRecentImports()
    }

    private fun loadRecentImports() {
        viewModelScope.launch {
            repository.getAllStatementImports()
                .onEach { imports ->
                    _recentStatementImports.value = imports.take(10)
                }
                .launchIn(viewModelScope)
        }
    }

    // Step 1: Pick PDF and start immediate extraction on Dispatchers.IO
    fun startStatementImport(uri: Uri) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            _importState.value = ImportState.Extracting
            try {
                // Copy PDF file to internal storage
                val filePath = withContext(Dispatchers.IO) { saveFileToInternalStorage(uri) }
                val file = java.io.File(filePath)
                if (!file.exists()) {
                    _error.value = "Failed to access selected statement file"
                    _importState.value = ImportState.Error("Failed to access statement file.")
                    return@launch
                }

                _importState.value = ImportState.Processing("Extracting text and transactions...")

                // Parse directly on IO thread
                val parser = BankOfMaharashtraParser(MerchantNormalizer())
                val result: StatementExtractionResult = withContext(Dispatchers.IO) {
                    parser.parseStatement(file, context)
                }

                if (result.transactions.isEmpty()) {
                    _error.value = "No transactions found in this document. Please ensure it is a valid bank statement."
                    _importState.value = ImportState.Error("No transactions found in the statement. Please ensure it is a supported bank statement.")
                    return@launch
                }

                val statementId = java.util.UUID.randomUUID().toString()
                val statementImport = StatementImport(
                    id = statementId,
                    fileName = getFileName(uri),
                    filePath = filePath,
                    statementPeriodStart = result.statementPeriodStart,
                    statementPeriodEnd = result.statementPeriodEnd,
                    bankName = result.bankName,
                    totalTransactions = result.transactions.size,
                    status = StatementImportStatus.PENDING_REVIEW
                )

                withContext(Dispatchers.IO) {
                    repository.insertStatementImport(statementImport)
                }

                val transactionsWithId = result.transactions.map { tx ->
                    tx.copy(
                        statementId = statementId,
                        accountLabel = tx.accountLabel ?: result.bankName
                    )
                }

                _previewResult.value = PreviewResult(
                    statementImport = statementImport,
                    transactions = transactionsWithId,
                    duplicateCount = 0,
                    warnings = result.warnings,
                    openingBalance = result.openingBalance,
                    closingBalance = result.closingBalance,
                    totalDebits = result.totalDebits,
                    totalCredits = result.totalCredits,
                    expectedTransactionCount = result.expectedTransactionCount,
                    isReconciled = result.isReconciled,
                    validationSummary = result.validationSummary
                )
                _categorizationQueue.value = transactionsWithId
                _currentCategorizingIndex.value = 0
                _importState.value = ImportState.Categorizing
            } catch (e: Exception) {
                e.printStackTrace()
                val msg = e.localizedMessage ?: "Failed to process PDF statement"
                _error.value = msg
                _importState.value = ImportState.Error(msg)
            } finally {
                _isLoading.value = false
            }
        }
    }

    // Update category of a transaction at specific index
    fun updateTransactionCategory(index: Int, categoryId: Long) {
        val currentList = _categorizationQueue.value.toMutableList()
        if (index in currentList.indices) {
            currentList[index] = currentList[index].copy(
                categoryId = categoryId,
                isUserEdited = true
            )
            _categorizationQueue.value = currentList
        }
    }

    // Select category for current transaction and automatically advance to next
    fun selectCategoryAndNext(categoryId: Long) {
        val queue = _categorizationQueue.value.toMutableList()
        val index = _currentCategorizingIndex.value
        if (index in queue.indices) {
            queue[index] = queue[index].copy(
                categoryId = categoryId,
                isUserEdited = true
            )
            _categorizationQueue.value = queue
        }
        if (index + 1 < queue.size) {
            _currentCategorizingIndex.value = index + 1
        }
    }

    // Create a custom category (e.g. user typed purpose) and assign it to current transaction
    fun createCustomCategoryAndSelect(name: String, isExpense: Boolean) {
        viewModelScope.launch {
            val trimmedName = name.trim()
            if (trimmedName.isBlank()) return@launch

            val targetType = if (isExpense) CategoryType.EXPENSE else CategoryType.INCOME

            val existing = repository.getAllCategories().first().find {
                it.name.equals(trimmedName, ignoreCase = true) && it.type == targetType
            }

            val categoryId = if (existing != null) {
                existing.id
            } else {
                val newCat = Category.create(
                    name = trimmedName,
                    color = 0xFF5C6BC0.toInt(),
                    icon = "category",
                    type = targetType,
                    displayOrder = 99L,
                    isSystem = false,
                    createdAtMillis = System.currentTimeMillis(),
                    id = 0L
                )
                withContext(Dispatchers.IO) {
                    repository.insertCategory(newCat)
                }
            }

            selectCategoryAndNext(categoryId)
        }
    }

    fun goToNextTransaction() {
        val index = _currentCategorizingIndex.value
        if (index + 1 < _categorizationQueue.value.size) {
            _currentCategorizingIndex.value = index + 1
        }
    }

    fun goToPreviousTransaction() {
        val index = _currentCategorizingIndex.value
        if (index > 0) {
            _currentCategorizingIndex.value = index - 1
        }
    }

    fun setCurrentIndex(index: Int) {
        if (index in _categorizationQueue.value.indices) {
            _currentCategorizingIndex.value = index
        }
    }

    // Finalize import and persist all transactions to Room database
    fun importAllTransactions(onSuccess: (ImportSummary) -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val transactions = _categorizationQueue.value
                val statementId = _previewResult.value?.statementImport?.id ?: java.util.UUID.randomUUID().toString()
                val summary = withContext(Dispatchers.IO) {
                    repository.importTransactionsFromPreview(
                        transactions = transactions,
                        statementImport = StatementImport(
                            id = statementId,
                            fileName = "",
                            filePath = "",
                            statementPeriodStart = 0,
                            statementPeriodEnd = 0
                        )
                    )
                }
                _importState.value = ImportState.Completed
                onSuccess(summary)
            } catch (e: Exception) {
                e.printStackTrace()
                _error.value = "Failed to save transactions: ${e.message}"
                _importState.value = ImportState.Error("Failed to save transactions: ${e.message}")
            } finally {
                _isLoading.value = false
            }
        }
    }

    // Step 2: Check import status (legacy worker compatibility)
    fun checkImportStatus(statementId: String) {
        viewModelScope.launch {
            repository.getStatementImportById(statementId)?.let { statementImport ->
                when (statementImport.status) {
                    StatementImportStatus.PENDING_REVIEW -> {
                        getPreviewForStatement(statementId)
                    }
                    StatementImportStatus.COMPLETED -> {
                        _importState.value = ImportState.Completed
                    }
                    StatementImportStatus.FAILED -> {
                        _importState.value = ImportState.Error("Import failed. Please try again.")
                    }
                }
            }
        }
    }

    private fun getPreviewForStatement(statementId: String) {
        viewModelScope.launch {
            val statementImport = repository.getStatementImportById(statementId)
            statementImport?.extractedTextPath?.let { textPath ->
                val file = java.io.File(textPath)
                if (file.exists()) {
                    val text = file.readText()
                    val parser = BankOfMaharashtraParser(MerchantNormalizer())
                    val result = parser.parseText(text)
                    val transactions = result.transactions.map { tx ->
                        tx.copy(
                            statementId = statementId,
                            accountLabel = tx.accountLabel ?: result.bankName
                        )
                    }
                    _previewResult.value = PreviewResult(
                        statementImport = statementImport,
                        transactions = transactions,
                        duplicateCount = 0,
                        warnings = result.warnings,
                        openingBalance = result.openingBalance,
                        closingBalance = result.closingBalance,
                        totalDebits = result.totalDebits,
                        totalCredits = result.totalCredits,
                        expectedTransactionCount = result.expectedTransactionCount,
                        isReconciled = result.isReconciled,
                        validationSummary = result.validationSummary
                    )
                    _categorizationQueue.value = transactions
                    _importState.value = ImportState.Categorizing
                }
            }
        }
    }

    fun startCategorization(transactions: List<Transaction>) {
        _categorizationQueue.value = transactions.toMutableList()
        _currentCategorizingIndex.value = 0
        _importState.value = ImportState.Categorizing
    }

    val currentTransaction: Transaction?
        get() {
            val queue = _categorizationQueue.value
            val index = _currentCategorizingIndex.value
            return if (index < queue.size) queue[index] else null
        }

    fun categorizeCurrentTransaction(categoryId: Long) {
        selectCategoryAndNext(categoryId)
    }

    suspend fun importCategorizedTransactions(statementId: String): ImportSummary {
        val transactions = _categorizationQueue.value
        return repository.importTransactionsFromPreview(transactions, StatementImport(
            id = statementId,
            fileName = "",
            filePath = "",
            statementPeriodStart = 0,
            statementPeriodEnd = 0
        ))
    }

    private fun getFileName(uri: Uri): String {
        return "statement_${System.currentTimeMillis()}.pdf"
    }

    private fun saveFileToInternalStorage(uri: Uri): String {
        val fileName = "stmt_${System.currentTimeMillis()}.pdf"
        val file = java.io.File(context.filesDir, "statements/$fileName")
        file.parentFile?.mkdirs()
        context.contentResolver.openInputStream(uri)?.use { input ->
            file.outputStream().use { output ->
                input.copyTo(output)
            }
        }
        return file.absolutePath
    }

    fun resetToIdle() {
        _importState.value = ImportState.Idle
        _error.value = null
        _previewResult.value = null
        _categorizationQueue.value = emptyList()
        _currentCategorizingIndex.value = 0
    }

    fun setCategorizing() {
        _importState.value = ImportState.Categorizing
    }

    fun setCompleted() {
        _importState.value = ImportState.Completed
    }

    // Import state sealed class
    sealed interface ImportState {
        data object Idle : ImportState
        data object Extracting : ImportState
        data class Processing(val statementId: String) : ImportState
        data object Categorizing : ImportState
        data object ReadyToImport : ImportState
        data object Completed : ImportState
        data class Error(val message: String) : ImportState
    }

    data class PreviewResult(
        val statementImport: StatementImport,
        val transactions: List<Transaction>,
        val duplicateCount: Int,
        val warnings: List<String>,
        val openingBalance: Double? = null,
        val closingBalance: Double? = null,
        val totalDebits: Double? = null,
        val totalCredits: Double? = null,
        val expectedTransactionCount: Int? = null,
        val isReconciled: Boolean = true,
        val validationSummary: String? = null
    )

    class Factory(
        private val repository: LokiRepository,
        private val context: Context
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return FinanceViewModel(repository, context.applicationContext) as T
        }
    }
}
