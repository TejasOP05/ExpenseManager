package com.example.loki.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.loki.domain.model.StatementImportStatus

@Entity(tableName = "statement_imports")
data class StatementImportEntity(
    @PrimaryKey val id: String,
    val fileName: String,
    val filePath: String,
    val statementPeriodStart: Long,
    val statementPeriodEnd: Long,
    val bankName: String? = null,
    val totalTransactions: Int = 0,
    val importedAtMillis: Long = System.currentTimeMillis(),
    val status: StatementImportStatus = StatementImportStatus.PENDING_REVIEW,
    val extractedTextPath: String? = null
) {
    fun toDomain(): com.example.loki.domain.model.StatementImport {
        return com.example.loki.domain.model.StatementImport(
            id = id,
            fileName = fileName,
            filePath = filePath,
            statementPeriodStart = statementPeriodStart,
            statementPeriodEnd = statementPeriodEnd,
            bankName = bankName,
            totalTransactions = totalTransactions,
            importedAtMillis = importedAtMillis,
            status = status,
            extractedTextPath = extractedTextPath
        )
    }

    companion object {
        fun fromDomain(importItem: com.example.loki.domain.model.StatementImport): StatementImportEntity {
            return StatementImportEntity(
                id = importItem.id,
                fileName = importItem.fileName,
                filePath = importItem.filePath,
                statementPeriodStart = importItem.statementPeriodStart,
                statementPeriodEnd = importItem.statementPeriodEnd,
                bankName = importItem.bankName,
                totalTransactions = importItem.totalTransactions,
                importedAtMillis = importItem.importedAtMillis,
                status = importItem.status,
                extractedTextPath = importItem.extractedTextPath
            )
        }
    }
}