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
interface StatementImportDao {
    @Query("SELECT * FROM statement_imports ORDER BY importedAtMillis DESC")
    fun getAllStatementImports(): Flow<List<StatementImportEntity>>

    @Query("SELECT * FROM statement_imports WHERE id = :id")
    suspend fun getStatementImportById(id: String): StatementImportEntity?

    @Query("SELECT * FROM statement_imports WHERE status = :status ORDER BY importedAtMillis DESC")
    fun getStatementImportsByStatus(status: com.example.loki.domain.model.StatementImportStatus): Flow<List<StatementImportEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStatementImport(importItem: StatementImportEntity): Long

    @Update
    suspend fun updateStatementImport(importItem: StatementImportEntity): Int

    @Delete
    suspend fun deleteStatementImport(importItem: StatementImportEntity): Int

    @Query("DELETE FROM statement_imports WHERE id = :id")
    suspend fun deleteStatementImportById(id: String): Int

    @Query("DELETE FROM statement_imports")
    suspend fun deleteAllStatementImports(): Int

    @Query("UPDATE statement_imports SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: String, status: com.example.loki.domain.model.StatementImportStatus): Int
}