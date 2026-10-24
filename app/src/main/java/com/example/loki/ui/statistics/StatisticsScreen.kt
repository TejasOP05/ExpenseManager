package com.example.loki.ui.statistics

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.loki.LokiApplication
import com.example.loki.ui.components.LokiCard
import com.example.loki.ui.components.LokiSectionHeader
import com.example.loki.ui.finance.DonutChart
import com.patrykandpatrick.vico.compose.chart.Chart
import com.patrykandpatrick.vico.compose.chart.column.columnChart
import com.patrykandpatrick.vico.core.entry.FloatEntry
import com.patrykandpatrick.vico.core.entry.entryModelOf

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatisticsScreen(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val app = context.applicationContext as LokiApplication
    val repository = app.repository
    
    val viewModel: StatisticsViewModel = viewModel(
        factory = StatisticsViewModelFactory(repository)
    )

    val state by viewModel.uiState.collectAsState()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(8.dp))
            FilterRow(
                currentFilter = state.filter,
                onFilterSelected = { viewModel.setFilter(it) }
            )
        }

        item {
            SummaryCards(state.totalIncome, state.totalExpense, state.netCashFlow)
        }

        item {
            LokiSectionHeader(title = "Spending Trend", actionText = "")
            if (state.spendingTrend.isNotEmpty()) {
                val entries = state.spendingTrend.mapIndexed { index, pair ->
                    FloatEntry(x = index.toFloat(), y = pair.second.toFloat())
                }
                Chart(
                    chart = columnChart(),
                    model = entryModelOf(entries),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                )
            } else {
                Text("No data for this period", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        item {
            LokiSectionHeader(title = "Category Breakdown", actionText = "")
            if (state.categoryTotals.isNotEmpty()) {
                val catValues = state.categoryTotals.values.map { it.toFloat() }.toList()
                val catColors = listOf(
                    androidx.compose.ui.graphics.Color(0xFFE57373),
                    androidx.compose.ui.graphics.Color(0xFF81C784),
                    androidx.compose.ui.graphics.Color(0xFF64B5F6),
                    androidx.compose.ui.graphics.Color(0xFFFFD54F),
                    androidx.compose.ui.graphics.Color(0xFFBA68C8)
                )
                DonutChart(values = catValues, colors = catColors)
                Column(modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
                    state.categoryTotals.entries.sortedByDescending { it.value }.forEachIndexed { index, entry ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
                            Box(modifier = Modifier.size(12.dp).background(catColors.getOrElse(index % catColors.size) { androidx.compose.ui.graphics.Color.Gray }, CircleShape))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "${entry.key}: ₹${"%,.2f".format(entry.value)}",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            } else {
                Text("No data for this period", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        item {
            LokiSectionHeader(title = "Top Merchants", actionText = "")
        }

        if (state.topMerchants.isEmpty()) {
            item {
                Text("No data for this period", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            items(state.topMerchants) { merchant ->
                LokiCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(merchant.first, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                        Text("₹${"%,.2f".format(merchant.second)}", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
fun FilterRow(currentFilter: DateFilter, onFilterSelected: (DateFilter) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterChip(
            selected = currentFilter == DateFilter.THIS_MONTH,
            onClick = { onFilterSelected(DateFilter.THIS_MONTH) },
            label = { Text("This Month") }
        )
        FilterChip(
            selected = currentFilter == DateFilter.LAST_MONTH,
            onClick = { onFilterSelected(DateFilter.LAST_MONTH) },
            label = { Text("Last Month") }
        )
        FilterChip(
            selected = currentFilter == DateFilter.LAST_3_MONTHS,
            onClick = { onFilterSelected(DateFilter.LAST_3_MONTHS) },
            label = { Text("Last 3 Months") }
        )
    }
}

@Composable
fun SummaryCards(income: Double, expense: Double, net: Double) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        LokiCard(modifier = Modifier.weight(1f)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text("Income", style = MaterialTheme.typography.labelMedium)
                Text("₹${"%,.0f".format(income)}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            }
        }
        LokiCard(modifier = Modifier.weight(1f)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text("Expense", style = MaterialTheme.typography.labelMedium)
                Text("₹${"%,.0f".format(expense)}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
            }
        }
    }
    Spacer(modifier = Modifier.height(8.dp))
    LokiCard(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Net Cash Flow", style = MaterialTheme.typography.titleMedium)
            Text("₹${"%,.0f".format(net)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}
