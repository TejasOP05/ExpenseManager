package com.example.loki.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.loki.data.DefaultLokiRepository
import com.example.loki.data.local.LokiDatabase
import com.example.loki.data.local.StatementImportEntity
import com.example.loki.domain.finance.BankOfMaharashtraParser
import com.example.loki.domain.finance.MerchantNormalizer
import com.example.loki.domain.model.ParsedTransaction
import com.example.loki.domain.model.StatementExtractionResult
import com.example.loki.domain.model.StatementImportStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class StatementImportWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    companion object {
        const val KEY_STATEMENT_ID = "statement_id"
    }

    private val repository = DefaultLokiRepository(
        context = appContext,
        database = LokiDatabase.getDatabase(appContext)
    )
    private val parser = BankOfMaharashtraParser(MerchantNormalizer())
    private val normalizer = MerchantNormalizer()

    override suspend fun doWork(): Result {
        val statementId = inputData.getString(KEY_STATEMENT_ID) ?: return Result.failure()

        return withContext(Dispatchers.IO) {
            try {
                // Get statement import record
                val statementImport = repository.getStatementImportById(statementId)
                    ?: return@withContext Result.failure()

                // Read the PDF file
                val file = java.io.File(statementImport.filePath)
                if (!file.exists()) {
                    repository.markStatementImportFailed(statementId)
                    return@withContext Result.failure()
                }

                // Parse the PDF
                val extractionResult = parser.parseStatement(file, applicationContext)

                // Statement transactions with statementId attached
                val transactions = extractionResult.transactions.map { tx ->
                    tx.copy(
                        statementId = statementId,
                        accountLabel = statementImport.bankName ?: tx.accountLabel
                    )
                }

                // Save extracted text for potential re-processing
                val extractedTextPath = saveExtractedText(statementId, extractionResult.rawExtractedText)

                // Update statement import with results
                val updatedImport = StatementImportEntity.fromDomain(statementImport.copy(
                    totalTransactions = transactions.size,
                    status = StatementImportStatus.PENDING_REVIEW,
                    extractedTextPath = extractedTextPath,
                    statementPeriodStart = extractionResult.statementPeriodStart,
                    statementPeriodEnd = extractionResult.statementPeriodEnd,
                    bankName = extractionResult.bankName
                ))
                repository.updateStatementImport(updatedImport.toDomain())

                Result.success()
            } catch (e: Exception) {
                e.printStackTrace()
                repository.markStatementImportFailed(statementId)
                Result.failure()
            }
        }
    }

    private fun saveExtractedText(statementId: String, text: String?): String? {
        return text?.let {
            val file = java.io.File(applicationContext.cacheDir, "extracted_$statementId.txt")
            file.writeText(it)
            file.absolutePath
        }
    }
}