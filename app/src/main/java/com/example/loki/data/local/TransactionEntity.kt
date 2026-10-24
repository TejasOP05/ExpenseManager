package com.example.loki.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.loki.domain.model.TransactionType

@Entity(
    tableName = "transactions",
    indices = [
        Index(value = ["dateMillis"]),
        Index(value = ["categoryId"]),
        Index(value = ["statementId"]),
        Index(value = ["importReference"])
    ],
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.RESTRICT
        )
    ]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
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
    fun toDomain(): com.example.loki.domain.model.Transaction {
        return com.example.loki.domain.model.Transaction(
            id = id,
            dateMillis = dateMillis,
            description = description,
            amountPaise = amountPaise,
            type = type,
            categoryId = categoryId,
            merchant = merchant,
            referenceNumber = referenceNumber,
            balanceAfterPaise = balanceAfterPaise,
            accountLabel = accountLabel,
            source = source,
            importReference = importReference,
            statementId = statementId,
            isUserEdited = isUserEdited,
            confidenceScore = confidenceScore,
            createdAtMillis = createdAtMillis
        )
    }

    companion object {
        fun fromDomain(tx: com.example.loki.domain.model.Transaction): TransactionEntity {
            return TransactionEntity(
                id = tx.id,
                dateMillis = tx.dateMillis,
                description = tx.description,
                amountPaise = tx.amountPaise,
                type = tx.type,
                categoryId = tx.categoryId,
                merchant = tx.merchant,
                referenceNumber = tx.referenceNumber,
                balanceAfterPaise = tx.balanceAfterPaise,
                accountLabel = tx.accountLabel,
                source = tx.source,
                importReference = tx.importReference,
                statementId = tx.statementId,
                isUserEdited = tx.isUserEdited,
                confidenceScore = tx.confidenceScore,
                createdAtMillis = tx.createdAtMillis
            )
        }
    }
}