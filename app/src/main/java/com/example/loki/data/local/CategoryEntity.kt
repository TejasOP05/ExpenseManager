package com.example.loki.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.loki.domain.model.Category
import com.example.loki.domain.model.CategoryType

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val color: Int,
    val icon: String,
    val type: CategoryType,
    val displayOrder: Long,
    val isSystem: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    fun toDomain(): Category {
        return Category.create(
            name = name,
            color = color,
            icon = icon,
            type = type,
            displayOrder = displayOrder,
            isSystem = isSystem,
            createdAtMillis = createdAtMillis,
            id = id
        )
    }

    companion object {
        fun fromDomain(category: Category): CategoryEntity {
            return CategoryEntity(
                id = category.id,
                name = category.name,
                color = category.color,
                icon = category.icon,
                type = category.type,
                displayOrder = category.displayOrder,
                isSystem = category.isSystem,
                createdAtMillis = category.createdAtMillis
            )
        }
    }
}