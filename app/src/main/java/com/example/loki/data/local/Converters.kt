package com.example.loki.data.local

import androidx.room.TypeConverter
import com.example.loki.domain.model.CategoryType
import com.example.loki.domain.model.StatementImportStatus
import com.example.loki.domain.model.TransactionType

class Converters {
    @TypeConverter
    fun fromTransactionType(type: TransactionType): String {
        return type.name
    }

    @TypeConverter
    fun toTransactionType(name: String): TransactionType {
        return TransactionType.valueOf(name)
    }

    @TypeConverter
    fun fromCategoryType(type: CategoryType): String {
        return type.name
    }

    @TypeConverter
    fun toCategoryType(name: String): CategoryType {
        return CategoryType.valueOf(name)
    }

    @TypeConverter
    fun fromStatementImportStatus(status: StatementImportStatus): String {
        return status.name
    }

    @TypeConverter
    fun toStatementImportStatus(name: String): StatementImportStatus {
        return StatementImportStatus.valueOf(name)
    }
}