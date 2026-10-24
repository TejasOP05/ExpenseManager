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
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY type, displayOrder")
    fun getAllCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY type, displayOrder")
    suspend fun getAllCategoriesList(): List<CategoryEntity>

    @Query("SELECT * FROM categories WHERE type = :type ORDER BY displayOrder")
    fun getCategoriesByType(type: com.example.loki.domain.model.CategoryType): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories WHERE type = :type ORDER BY displayOrder")
    suspend fun getCategoriesByTypeList(type: com.example.loki.domain.model.CategoryType): List<CategoryEntity>

    @Query("SELECT * FROM categories WHERE id = :id")
    suspend fun getCategoryById(id: Long): CategoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: CategoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategories(categories: List<CategoryEntity>): List<Long>

    @Update
    suspend fun updateCategory(category: CategoryEntity): Int

    @Delete
    suspend fun deleteCategory(category: CategoryEntity): Int

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteCategoryById(id: Long): Int

    @Query("UPDATE categories SET displayOrder = displayOrder + 1 WHERE type = :type AND displayOrder >= :newOrder")
    suspend fun shiftDisplayOrder(type: com.example.loki.domain.model.CategoryType, newOrder: Int): Int

    @Query("SELECT MAX(displayOrder) FROM categories WHERE type = :type")
    suspend fun getMaxDisplayOrder(type: com.example.loki.domain.model.CategoryType): Int?

    @Query("SELECT COUNT(*) FROM categories WHERE type = :type AND isSystem = 1")
    suspend fun getSystemCategoryCount(type: com.example.loki.domain.model.CategoryType): Int
}