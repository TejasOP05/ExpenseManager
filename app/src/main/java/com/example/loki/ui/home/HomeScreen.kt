package com.example.loki.ui.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.loki.data.LokiRepository
import com.example.loki.domain.model.Category
import com.example.loki.domain.model.FinanceOverview
import com.example.loki.domain.model.Transaction
import com.example.loki.ui.components.LokiCard
import com.example.loki.ui.components.LokiEmptyState
import com.example.loki.ui.components.LokiQuickAction
import com.example.loki.ui.components.LokiSectionHeader
import com.example.loki.ui.components.LokiStatCard
import com.example.loki.ui.components.getCategoryIcon
import com.example.loki.ui.finance.FinanceViewModel
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel = viewModel(),
    financeViewModel: FinanceViewModel = viewModel(),
    repository: LokiRepository,
    categories: List<Category>,
    onNavigateToImport: () -> Unit = {},
    onNavigateToTransactions: () -> Unit,
    onNavigateToAnalysis: () -> Unit,
    onNavigateToSettings: () -> Unit = {},
    onNavigateToCategories: () -> Unit
) {
    val overview by viewModel.overview.collectAsStateWithLifecycle()
    val recentTransactions by viewModel.recentTransactions.collectAsStateWithLifecycle()
    val currentMonthLabel by viewModel.currentMonthLabel.collectAsStateWithLifecycle()
    val importState by financeViewModel.importState.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Loki Finance") },
                actions = {
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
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
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Upload Statement CTA (prominent when no data overall)
            if (recentTransactions.isEmpty()) {
                UploadStatementCard(onClick = onNavigateToImport)
            } else {
                // Finance Overview Cards for strictly current month
                FinanceOverviewCards(overview = overview, monthLabel = currentMonthLabel)
            }

            // Quick Actions
            QuickActionsRow(
                onImportStatement = onNavigateToImport,
                onAddTransaction = onNavigateToTransactions,
                onViewAnalysis = onNavigateToAnalysis,
                onManageCategories = onNavigateToCategories
            )

            // Recent Transactions
            LokiSectionHeader(
                title = "Recent Transactions",
                actionText = "View All",
                onActionClick = onNavigateToTransactions
            )

            if (recentTransactions.isEmpty()) {
                LokiEmptyState(
                    icon = Icons.Default.ReceiptLong,
                    title = "No recent transactions",
                    description = "Transactions will appear here"
                )
            } else {
                RecentTransactionsList(
                    transactions = recentTransactions,
                    categories = categories,
                    modifier = Modifier.weight(1f)
                )
            }

            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.padding(16.dp).fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun UploadStatementCard(onClick: () -> Unit) {
    LokiCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(
                imageVector = Icons.Default.CloudUpload,
                contentDescription = "Upload",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(64.dp)
            )
            Text(
                text = "Get Started",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Import your Bank of Maharashtra statement to automatically extract and categorize transactions",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Button(
                onClick = onClick,
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Import Statement")
            }
        }
    }
}

@Composable
fun FinanceOverviewCards(overview: FinanceOverview, monthLabel: String = "") {
    Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (monthLabel.isNotBlank()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Current Month ($monthLabel)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                ) {
                    Text(
                        text = "${overview.transactionCount} transactions",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LokiStatCard(
                title = "Income",
                value = "₹${formatAmount(overview.totalIncome)}",
                accentColor = MaterialTheme.colorScheme.tertiary,
                icon = Icons.Default.TrendingUp,
                modifier = Modifier.weight(1f)
            )
            LokiStatCard(
                title = "Expenses",
                value = "₹${formatAmount(overview.totalExpense)}",
                accentColor = MaterialTheme.colorScheme.error,
                icon = Icons.Default.TrendingDown,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LokiStatCard(
                title = "Net Flow",
                value = "₹${formatAmount(overview.netCashFlow)}",
                accentColor = if (overview.netCashFlow >= 0) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error,
                icon = if (overview.netCashFlow >= 0) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                modifier = Modifier.weight(1f)
            )
            LokiStatCard(
                title = "Avg / Day",
                value = "₹${formatAmount(if (overview.totalExpense > 0) overview.totalExpense / 30.0 else 0.0)}",
                accentColor = MaterialTheme.colorScheme.primary,
                icon = Icons.Default.CalendarMonth,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun QuickActionsRow(
    onImportStatement: () -> Unit,
    onAddTransaction: () -> Unit,
    onViewAnalysis: () -> Unit,
    onManageCategories: () -> Unit
) {
    Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        LokiSectionHeader(title = "Quick Actions")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LokiQuickAction(
                icon = Icons.Default.PictureAsPdf,
                label = "Import Statement",
                color = MaterialTheme.colorScheme.primary,
                onClick = onImportStatement,
                modifier = Modifier.weight(1f)
            )
            LokiQuickAction(
                icon = Icons.Default.Add,
                label = "Add Transaction",
                color = MaterialTheme.colorScheme.tertiary,
                onClick = onAddTransaction,
                modifier = Modifier.weight(1f)
            )
            LokiQuickAction(
                icon = Icons.Default.Analytics,
                label = "View Analysis",
                color = MaterialTheme.colorScheme.secondary,
                onClick = onViewAnalysis,
                modifier = Modifier.weight(1f)
            )
            LokiQuickAction(
                icon = Icons.Default.Category,
                label = "Categories",
                color = MaterialTheme.colorScheme.outline,
                onClick = onManageCategories,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun RecentTransactionsList(
    transactions: List<Transaction>,
    categories: List<Category>,
    modifier: Modifier = Modifier
) {
    val catMap = categories.associateBy { it.id }
    val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())

    LazyColumn(
        modifier = modifier.padding(16.dp).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(transactions.take(10)) { tx ->
            val category = catMap[tx.categoryId]
            val catName = category?.name ?: "Unknown"
            val catColor = category?.color ?: 0xFF9E9E9E.toInt()
            val catIcon = category?.icon?.let { getCategoryIcon(it) } ?: Icons.Default.Category

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(
                                    color = Color(catColor).copy(alpha = 0.15f),
                                    shape = RoundedCornerShape(10.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = catIcon,
                                contentDescription = catName,
                                tint = Color(catColor),
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(horizontalAlignment = Alignment.Start) {
                            Text(
                                text = catName,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = dateFormat.format(Date(tx.dateMillis)),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = "${if (tx.isExpense) "-" else "+"}₹${formatAmount(tx.amount)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (tx.isExpense) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary
                    )
                }
            }
        }
    }
}

private fun formatAmount(amount: Double): String {
    return DecimalFormat("#,##0.00", DecimalFormatSymbols(Locale.US)).format(amount)
}
