package com.example.loki.ui.category

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.loki.data.CategoryRepository
import com.example.loki.domain.model.Category
import com.example.loki.domain.model.CategoryType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.launchIn

class CategoryViewModel(private val categoryRepository: CategoryRepository) : ViewModel() {

    val scope = viewModelScope

    private val _expenseCategories = MutableStateFlow<List<Category>>(emptyList())
    val expenseCategories = _expenseCategories

    private val _incomeCategories = MutableStateFlow<List<Category>>(emptyList())
    val incomeCategories = _incomeCategories

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading

    private val _error = MutableStateFlow<String?>(null)
    val error = _error

    init {
        loadCategories()
    }

    private fun loadCategories() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                categoryRepository.getCategoriesByType(CategoryType.EXPENSE)
                    .onEach { _expenseCategories.value = it }
                    .launchIn(viewModelScope)

                categoryRepository.getCategoriesByType(CategoryType.INCOME)
                    .onEach { _incomeCategories.value = it }
                    .launchIn(viewModelScope)
            } catch (e: Exception) {
                _error.value = e.message
            } finally {
                _isLoading.value = false
            }
        }
    }

    suspend fun addCategory(category: Category) {
        try {
            categoryRepository.insertCategory(category)
        } catch (e: Exception) {
            _error.value = "Failed to add category: ${e.message}"
        }
    }

    suspend fun updateCategory(category: Category) {
        try {
            categoryRepository.updateCategory(category)
        } catch (e: Exception) {
            _error.value = "Failed to update category: ${e.message}"
        }
    }

    suspend fun deleteCategory(category: Category) {
        if (category.isSystem) {
            _error.value = "Cannot delete system category"
            return
        }
        try {
            categoryRepository.deleteCategory(category)
        } catch (e: Exception) {
            _error.value = "Failed to delete category: ${e.message}"
        }
    }

    suspend fun reorderExpenseCategories(fromIndex: Int, toIndex: Int) {
        categoryRepository.reorderCategories(CategoryType.EXPENSE, fromIndex, toIndex)
    }

    suspend fun reorderIncomeCategories(fromIndex: Int, toIndex: Int) {
        categoryRepository.reorderCategories(CategoryType.INCOME, fromIndex, toIndex)
    }

    suspend fun resetToDefaults() {
        try {
            categoryRepository.resetToDefaults()
        } catch (e: Exception) {
            _error.value = "Failed to reset categories: ${e.message}"
        }
    }

    suspend fun getCategoryById(id: Long): Category? = categoryRepository.getCategoryById(id)

    class Factory(
        private val categoryRepository: CategoryRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CategoryViewModel(categoryRepository) as T
        }
    }
}