package com.example.loki.ui.category

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.loki.R
import com.example.loki.domain.model.Category
import com.example.loki.domain.model.CategoryType
import com.example.loki.ui.components.LokiCard
import com.example.loki.ui.components.LokiEmptyState
import com.example.loki.ui.components.LokiSectionHeader
import com.example.loki.ui.components.LokiStatCard
import com.example.loki.ui.components.getCategoryIcon
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun CategoryManagementScreen(
    viewModel: CategoryViewModel = viewModel(),
    onBack: () -> Unit
) {
    val expenseCategories by viewModel.expenseCategories.collectAsStateWithLifecycle()
    val incomeCategories by viewModel.incomeCategories.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()

    var showAddExpenseDialog by remember { mutableStateOf(false) }
    var showAddIncomeDialog by remember { mutableStateOf(false) }
    var newCategoryName by remember { mutableStateOf("") }
    var newCategoryIcon by remember { mutableStateOf("category") }
    var newCategoryColor by remember { mutableStateOf(0xFF26A69A.toInt()) }
    var editingCategory by remember { mutableStateOf<Category?>(null) }

    val icons = listOf(
        "restaurant", "shopping_cart", "directions_car", "receipt_long", "local_hospital",
        "category", "account_balance", "laptop", "trending_up", "card_giftcard",
        "assignment_return", "attach_money", "savings", "credit_card", "wallet"
    )

    val colors = listOf(
        0xFF26A69A.toInt(), 0xFF7E57C2.toInt(), 0xFFEF6C00.toInt(), 0xFFEC407A.toInt(), 0xFF42A5F5.toInt(),
        0xFF9E9E9E.toInt(), 0xFF66BB6A.toInt(), 0xFFFFA726.toInt(), 0xFF8D6E63.toInt(), 0xFF546E7A.toInt()
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Manage Categories") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.scope.launch { viewModel.resetToDefaults() } }) {
                        Icon(Icons.Default.Restore, contentDescription = "Reset to defaults")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.surface
    ) { paddingValues ->
        Column(
            modifier = Modifier.padding(paddingValues),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (isLoading) {
                LokiEmptyState(
                    icon = Icons.Default.HourglassEmpty,
                    title = "Loading...",
                    description = "Fetching categories"
                )
            } else {
                // Expense Categories Section
                CategorySection(
                    title = "Expense Categories",
                    type = CategoryType.EXPENSE,
                    categories = expenseCategories,
                    icons = icons,
                    colors = colors,
                    onAddClick = { showAddExpenseDialog = true },
                    onEditClick = { cat -> editingCategory = cat; showAddExpenseDialog = true; newCategoryName = cat.name; newCategoryIcon = cat.icon; newCategoryColor = cat.color },
                    onDeleteClick = { cat -> viewModel.scope.launch { viewModel.deleteCategory(cat) } },
                    onMoveUp = { index -> viewModel.scope.launch { viewModel.reorderExpenseCategories(index, index - 1) } },
                    onMoveDown = { index -> viewModel.scope.launch { viewModel.reorderExpenseCategories(index, index + 1) } }
                )

                Divider(color = MaterialTheme.colorScheme.outlineVariant)

                // Income Categories Section
                CategorySection(
                    title = "Income Categories",
                    type = CategoryType.INCOME,
                    categories = incomeCategories,
                    icons = icons,
                    colors = colors,
                    onAddClick = { showAddIncomeDialog = true },
                    onEditClick = { cat -> editingCategory = cat; showAddIncomeDialog = true; newCategoryName = cat.name; newCategoryIcon = cat.icon; newCategoryColor = cat.color },
                    onDeleteClick = { cat -> viewModel.scope.launch { viewModel.deleteCategory(cat) } },
                    onMoveUp = { index -> viewModel.scope.launch { viewModel.reorderIncomeCategories(index, index - 1) } },
                    onMoveDown = { index -> viewModel.scope.launch { viewModel.reorderIncomeCategories(index, index + 1) } }
                )
            }

            if (error != null) {
                Text(
                    text = error!!,
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    }

    // Add/Edit Dialog
    if (showAddExpenseDialog || showAddIncomeDialog) {
        val isExpense = showAddExpenseDialog
        val type = if (isExpense) CategoryType.EXPENSE else CategoryType.INCOME

        AlertDialog(
            onDismissRequest = {
                showAddExpenseDialog = false
                showAddIncomeDialog = false
                editingCategory = null
                newCategoryName = ""
            },
            title = { Text(if (editingCategory != null) "Edit Category" else "Add ${if (isExpense) "Expense" else "Income"} Category") },
            text = {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    OutlinedTextField(
                        value = newCategoryName,
                        onValueChange = { newCategoryName = it },
                        label = { Text("Category Name") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text)
                    )

                    Text("Icon", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        icons.forEach { iconName ->
                            val isSelected = newCategoryIcon == iconName
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = getCategoryIcon(iconName),
                                    contentDescription = iconName,
                                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .size(40.dp)
                                        .background(
                                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .fillMaxWidth()
                                        .clickable { newCategoryIcon = iconName }
                                )
                                Text(iconName, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }

                    Text("Color", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        colors.forEach { color ->
                            val isSelected = newCategoryColor == color
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(
                                        color = Color(color),
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .border(
                                        width = if (isSelected) 3.dp else 0.dp,
                                        color = MaterialTheme.colorScheme.primary,
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .clickable { newCategoryColor = color }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (editingCategory != null) {
                            val updated = Category.create(
                                name = newCategoryName,
                                color = newCategoryColor,
                                icon = newCategoryIcon,
                                type = editingCategory!!.type,
                                displayOrder = editingCategory!!.displayOrder,
                                isSystem = editingCategory!!.isSystem,
                                createdAtMillis = editingCategory!!.createdAtMillis,
                                id = editingCategory!!.id
                            )
                            viewModel.scope.launch { viewModel.updateCategory(updated) }
                        } else {
                            val newCategory = Category.create(
                                name = newCategoryName,
                                color = newCategoryColor,
                                icon = newCategoryIcon,
                                type = type,
                                displayOrder = 99L,
                                isSystem = false,
                                createdAtMillis = System.currentTimeMillis(),
                                id = 0L
                            )
                            viewModel.scope.launch { viewModel.addCategory(newCategory) }
                        }
                        showAddExpenseDialog = false
                        showAddIncomeDialog = false
                        editingCategory = null
                        newCategoryName = ""
                    },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text(if (editingCategory != null) "Save" else "Add")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showAddExpenseDialog = false
                    showAddIncomeDialog = false
                    editingCategory = null
                    newCategoryName = ""
                }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun CategorySection(
    title: String,
    type: CategoryType,
    categories: List<Category>,
    icons: List<String>,
    colors: List<Int>,
    onAddClick: () -> Unit,
    onEditClick: (Category) -> Unit,
    onDeleteClick: (Category) -> Unit,
    onMoveUp: (Int) -> Unit,
    onMoveDown: (Int) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LokiSectionHeader(title = title)
            IconButton(onClick = onAddClick) {
                Icon(Icons.Default.Add, contentDescription = "Add category")
            }
        }

        if (categories.isEmpty()) {
            LokiEmptyState(
                icon = getCategoryIcon("category"),
                title = "No $title yet",
                description = "Tap + to create your first category"
            )
        } else {
            androidx.compose.foundation.lazy.LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(categories) { category ->
                    val index = categories.indexOf(category)
                    CategoryRow(
                        category = category,
                        index = index,
                        isLast = index == categories.lastIndex,
                        onEdit = { onEditClick(category) },
                        onDelete = { if (!category.isSystem) onDeleteClick(category) },
                        onMoveUp = { if (index > 0) onMoveUp(index) },
                        onMoveDown = { if (index < categories.lastIndex) onMoveDown(index) }
                    )
                }
            }
        }
    }
}

@Composable
fun CategoryRow(
    category: Category,
    index: Int,
    isLast: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Category info
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = getCategoryIcon(category.icon),
                    contentDescription = category.name,
                    tint = Color(category.color),
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = category.name,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium
                    )
                    if (category.isSystem) {
                        Text(
                            text = "System category",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Actions
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // Move up
                if (index > 0) {
                    IconButton(onClick = onMoveUp) {
                        Icon(Icons.Default.ArrowUpward, contentDescription = "Move up")
                    }
                }
                // Move down
                if (!isLast) {
                    IconButton(onClick = onMoveDown) {
                        Icon(Icons.Default.ArrowDownward, contentDescription = "Move down")
                    }
                }
                // Edit
                IconButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit")
                }
                // Delete (only for non-system)
                if (!category.isSystem) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}