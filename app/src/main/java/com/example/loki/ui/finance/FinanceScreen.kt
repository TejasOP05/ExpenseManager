package com.example.loki.ui.finance

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.loki.LokiApplication
import com.example.loki.data.LokiRepository
import com.example.loki.domain.finance.CsvColumnMapping
import com.example.loki.domain.model.LokiBill
import com.example.loki.domain.model.LokiTransaction
import com.example.loki.theme.LokiErrorRed
import com.example.loki.theme.LokiSuccessGreen
import com.example.loki.theme.LokiWarningAmber
import com.example.loki.ui.components.LokiBadge
import com.example.loki.ui.components.LokiCard
import com.example.loki.ui.components.LokiSectionHeader

@Composable
fun FinanceScreen(
    modifier: Modifier = Modifier,
    onNavigateToStatistics: () -> Unit = {}
) {
    val context = LocalContext.current
    val app = context.applicationContext as LokiApplication
    val repository = app.repository
    
    val viewModel: FinanceViewModel = viewModel(
        factory = FinanceViewModelFactory(context, repository)
    )

    val overview by repository.getFinanceOverview().collectAsState(initial = com.example.loki.domain.model.FinanceOverview(0.0, 0.0, 0, 0))
    val bills by repository.getBills().collectAsState(initial = emptyList())
    val transactions by repository.getRecentTransactions().collectAsState(initial = emptyList())
    
    val importPreviewTransactions by viewModel.importPreviewTransactions.collectAsState()
    val importResultMsg by viewModel.importResultMsg.collectAsState()

    var showMappingDialog by remember { mutableStateOf(false) }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var showAddExpenseDialog by remember { mutableStateOf(false) }

    val csvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            selectedUri = uri
            showMappingDialog = true
        }
    }
    
    val pdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            viewModel.parsePdfForPreview(uri)
        }
    }

    importResultMsg?.let { msg ->
        LaunchedEffect(msg) {
            android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_LONG).show()
            viewModel.dismissMessage()
        }
    }

    if (showAddExpenseDialog) {
        AddTransactionDialog(
            onDismiss = { showAddExpenseDialog = false },
            onSave = { entity ->
                viewModel.addTransaction(entity)
                showAddExpenseDialog = false
            }
        )
    }

    if (showMappingDialog && selectedUri != null) {
        ColumnMappingDialog(
            onDismiss = { showMappingDialog = false },
            onConfirm = { mapping ->
                showMappingDialog = false
                viewModel.parseCsvForPreview(selectedUri!!, mapping)
            }
        )
    }

    if (importPreviewTransactions.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { viewModel.clearPreview() },
            title = { Text("Preview Import") },
            text = {
                Column {
                    Text("Found ${importPreviewTransactions.size} transactions.")
                    Spacer(Modifier.height(8.dp))
                    LazyColumn(modifier = Modifier.heightIn(max = 300.dp)) {
                        items(importPreviewTransactions.take(10)) { tx ->
                            Text("${java.text.SimpleDateFormat("MMM dd").format(java.util.Date(tx.dateMillis))} - ${tx.description} : ₹${tx.amountPaise / 100.0}")
                        }
                    }
                    if (importPreviewTransactions.size > 10) {
                        Text("...and ${importPreviewTransactions.size - 10} more")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.confirmImport() }) {
                    Text("Import")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.clearPreview() }) {
                    Text("Cancel")
                }
            }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(8.dp))
            FinanceSummaryHeader(
                monthlySpend = overview.monthlySpendTotal,
                upcomingBills = overview.upcomingBillsTotal
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { showAddExpenseDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Add Expense")
                }
                OutlinedButton(
                    onClick = { csvLauncher.launch(arrayOf("text/comma-separated-values", "text/csv", "*/*")) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(imageVector = Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Import CSV")
                }
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { pdfLauncher.launch(arrayOf("application/pdf")) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(imageVector = Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Import BOM PDF Statement")
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedButton(
                onClick = onNavigateToStatistics,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("See Advanced Statistics")
            }
        }


        item {
            LokiSectionHeader(title = "Recent Transactions", actionText = "${transactions.size} Items")
        }

        if (transactions.isEmpty()) {
            item {
                Text("No transactions found. Add or import to see them here.", modifier = Modifier.padding(16.dp))
            }
        } else {
            items(transactions) { tx ->
                FinanceTransactionItem(transaction = tx)
            }
        }

        item {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun ColumnMappingDialog(
    onDismiss: () -> Unit,
    onConfirm: (CsvColumnMapping) -> Unit
) {
    var dateCol by remember { mutableStateOf("0") }
    var descCol by remember { mutableStateOf("1") }
    var amountCol by remember { mutableStateOf("2") }
    var dateFormat by remember { mutableStateOf("dd/MM/yyyy") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("CSV Column Mapping") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Enter column indexes (0-based):")
                OutlinedTextField(value = dateCol, onValueChange = { dateCol = it }, label = { Text("Date Column") })
                OutlinedTextField(value = dateFormat, onValueChange = { dateFormat = it }, label = { Text("Date Format (e.g. dd/MM/yyyy)") })
                OutlinedTextField(value = descCol, onValueChange = { descCol = it }, label = { Text("Description Column") })
                OutlinedTextField(value = amountCol, onValueChange = { amountCol = it }, label = { Text("Amount Column (single col with sign)") })
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val mapping = CsvColumnMapping(
                    dateColumnIndex = dateCol.toIntOrNull() ?: 0,
                    descriptionColumnIndex = descCol.toIntOrNull() ?: 1,
                    amountColumnIndex = amountCol.toIntOrNull(),
                    dateFormat = dateFormat
                )
                onConfirm(mapping)
            }) {
                Text("Parse")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun FinanceSummaryHeader(monthlySpend: Double, upcomingBills: Double) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = "CURRENT MONTH EXPENSES",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "₹${"%,.2f".format(monthlySpend)}",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Upcoming Bills",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                    Text(
                        text = "₹${"%,.2f".format(upcomingBills)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                LokiBadge(
                    text = "100% Calculated Locally",
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun FinanceTransactionItem(transaction: LokiTransaction) {
    LokiCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(
                        if (transaction.isDebit) LokiErrorRed.copy(alpha = 0.1f) else LokiSuccessGreen.copy(alpha = 0.1f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (transaction.isDebit) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward,
                    contentDescription = null,
                    tint = if (transaction.isDebit) LokiErrorRed else LokiSuccessGreen,
                    modifier = Modifier.size(18.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = transaction.description,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "${transaction.category} • ${transaction.dateText}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = "${if (transaction.isDebit) "-" else "+"}₹${"%,.2f".format(transaction.amount)}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (transaction.isDebit) MaterialTheme.colorScheme.onSurface else LokiSuccessGreen
            )
        }
    }
}
