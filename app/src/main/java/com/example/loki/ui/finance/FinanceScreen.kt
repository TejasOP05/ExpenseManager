package com.example.loki.ui.finance

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.loki.R
import com.example.loki.data.LokiRepository
import com.example.loki.domain.model.Category
import com.example.loki.domain.model.Transaction
import com.example.loki.domain.model.TransactionType
import com.example.loki.ui.components.LokiCard
import com.example.loki.ui.components.LokiEmptyState
import com.example.loki.ui.components.LokiSectionHeader
import com.example.loki.ui.components.LokiStatCard
import com.example.loki.ui.components.LokiQuickAction
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun FinanceScreen(
    viewModel: FinanceViewModel = viewModel(),
    repository: LokiRepository,
    categories: List<Category>,
    onNavigateToTransactions: () -> Unit,
    onNavigateToAnalysis: () -> Unit
) {
    val importState by viewModel.importState.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()

    val pickPdf = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { viewModel.startStatementImport(it) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Finance") },
                actions = {
                    IconButton(onClick = onNavigateToTransactions) {
                        Icon(Icons.Default.ReceiptLong, contentDescription = "Transactions")
                    }
                    IconButton(onClick = onNavigateToAnalysis) {
                        Icon(Icons.Default.Analytics, contentDescription = "Analysis")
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
            when (val state = importState) {
                is FinanceViewModel.ImportState.Idle -> {
                    // Upload Statement CTA
                    LokiCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        onClick = { pickPdf.launch(arrayOf("application/pdf")) }
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PictureAsPdf,
                                contentDescription = "Upload",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(64.dp)
                            )
                            Text(
                                text = "Import Bank Statement",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Select a Bank of Maharashtra PDF statement to extract transactions",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = { pickPdf.launch(arrayOf("application/pdf")) },
                                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Choose PDF File")
                            }
                        }
                    }

                    // Quick Actions
                    LokiSectionHeader(
                        title = "Quick Actions",
                        actionText = "View All",
                        onActionClick = onNavigateToTransactions
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        androidx.compose.material3.FilledTonalButton(
                            onClick = { /* TODO: Add manual transaction */ },
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Add")
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Add Transaction")
                            }
                        }
                        androidx.compose.material3.FilledTonalButton(
                            onClick = onNavigateToAnalysis,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Analytics, contentDescription = "Analysis")
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("View Analysis")
                            }
                        }
                    }
                }

                is FinanceViewModel.ImportState.Extracting -> {
                    CircularProgressIndicator(modifier = Modifier.padding(16.dp))
                }

                is FinanceViewModel.ImportState.Processing -> {
                    CircularProgressIndicator(modifier = Modifier.padding(16.dp))
                }

                is FinanceViewModel.ImportState.Categorizing -> {
                    Text(
                        "Categorizing transactions...",
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.padding(16.dp).fillMaxWidth()
                    )
                }

                is FinanceViewModel.ImportState.ReadyToImport -> {
                    Text(
                        "Ready to import",
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.padding(16.dp).fillMaxWidth()
                    )
                }

                is FinanceViewModel.ImportState.Completed -> {
                    Text(
                        "Statement imported successfully!",
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.padding(16.dp).fillMaxWidth()
                    )
                }

                is FinanceViewModel.ImportState.Error -> {
                    Text(
                        state.message,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(16.dp).fillMaxWidth()
                    )
                }
            }
        }
    }
}