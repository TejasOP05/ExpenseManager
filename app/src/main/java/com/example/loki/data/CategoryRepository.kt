package com.example.loki.data

import com.example.loki.data.local.CategoryEntity
import com.example.loki.domain.model.Category
import com.example.loki.domain.model.CategoryType
import kotlinx.coroutines.flow.Flow

class CategoryRepository(private val repository: LokiRepository) {

    fun getAllCategories(): Flow<List<Category>> = repository.getAllCategories()

    fun getCategoriesByType(type: CategoryType): Flow<List<Category>> = repository.getCategoriesByType(type)

    suspend fun getCategoryById(id: Long): Category? = repository.getCategoryById(id)

    suspend fun insertCategory(category: Category): Long = repository.insertCategory(category)

    suspend fun updateCategory(category: Category) = repository.updateCategory(category)

    suspend fun deleteCategory(category: Category) = repository.deleteCategory(category)

    suspend fun reorderCategories(type: CategoryType, fromIndex: Int, toIndex: Int) = repository.reorderCategories(type, fromIndex, toIndex)

    suspend fun resetToDefaults() = repository.resetToDefaultCategories()
}