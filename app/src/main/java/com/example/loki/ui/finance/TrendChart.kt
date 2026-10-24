package com.example.loki.ui.finance

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.loki.domain.model.Transaction
import com.patrykandpatrick.vico.compose.chart.Chart
import com.patrykandpatrick.vico.compose.chart.column.columnChart
import com.patrykandpatrick.vico.core.entry.FloatEntry
import com.patrykandpatrick.vico.core.entry.entryModelOf

@Composable
fun TrendChart(transactions: List<Transaction>, modifier: Modifier = Modifier) {
    if (transactions.isEmpty()) return
    
    // Group expenses by date (simplified for the last N transactions)
    // We reverse so chronological order is left to right
    val expenses = transactions.filter { it.isExpense }.reversed()
    val entries = expenses.mapIndexed { index, tx -> 
        FloatEntry(x = index.toFloat(), y = tx.amount.toFloat()) 
    }
    
    if (entries.isEmpty()) return
    
    val chartEntryModel = entryModelOf(entries)
    Chart(
        chart = columnChart(),
        model = chartEntryModel,
        modifier = modifier.fillMaxWidth().height(200.dp)
    )
}
