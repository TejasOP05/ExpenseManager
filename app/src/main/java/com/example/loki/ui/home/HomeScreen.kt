package com.example.loki.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddAlert
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PostAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.loki.domain.model.LokiBill
import com.example.loki.domain.model.LokiDocument
import com.example.loki.domain.model.LokiReminder
import com.example.loki.domain.model.ReminderPriority
import com.example.loki.theme.LokiAmberTertiaryDark
import com.example.loki.theme.LokiAmberTertiaryLight
import com.example.loki.theme.LokiErrorRed
import com.example.loki.theme.LokiInfoBlue
import com.example.loki.theme.LokiPurpleVault
import com.example.loki.theme.LokiSuccessGreen
import com.example.loki.theme.LokiTealPrimaryDark
import com.example.loki.theme.LokiTealPrimaryLight
import com.example.loki.theme.LokiWarningAmber
import com.example.loki.ui.components.LokiBadge
import com.example.loki.ui.components.LokiCard
import com.example.loki.ui.components.LokiEmptyState
import com.example.loki.ui.components.LokiQuickActionButton
import com.example.loki.ui.components.LokiSectionHeader
import com.example.loki.ui.components.LokiStatCard
import com.example.loki.ui.navigation.LokiDestination

import com.example.loki.LokiApplication
import androidx.compose.ui.platform.LocalContext

@Composable
fun HomeScreen(
    onNavigate: (LokiDestination) -> Unit,
    modifier: Modifier = Modifier,
    onQuickPrompt: ((String) -> Unit)? = null
) {
    val context = LocalContext.current
    val app = context.applicationContext as LokiApplication
    val viewModel: HomeViewModel = viewModel(
        factory = HomeViewModel.Factory(app.repository)
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    when (val currentState = state) {
        is HomeUiState.Loading -> {
            Box(
                modifier = modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        }
        is HomeUiState.Error -> {
            LokiEmptyState(
                icon = Icons.Default.Refresh,
                title = "Unable to load dashboard",
                description = currentState.message,
                modifier = modifier.fillMaxSize()
            )
        }
        is HomeUiState.Success -> {
            HomeContent(
                state = currentState,
                onNavigate = onNavigate,
                onToggleEmpty = { viewModel.toggleEmptyState() },
                onQuickPrompt = onQuickPrompt,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun HomeContent(
    state: HomeUiState.Success,
    onNavigate: (LokiDestination) -> Unit,
    onToggleEmpty: () -> Unit,
    onQuickPrompt: ((String) -> Unit)?,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(4.dp))
            LokiAgentPromptBanner(
                onPromptSelected = { prompt ->
                    onQuickPrompt?.invoke(prompt)
                    onNavigate(LokiDestination.AGENT)
                },
                onChatClick = { onNavigate(LokiDestination.AGENT) }
            )
        }

        // Quick Actions Row
        item {
            LokiCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    LokiQuickActionButton(
                        icon = Icons.Default.PostAdd,
                        label = "Import Doc",
                        onClick = { onNavigate(LokiDestination.DOCUMENTS) }
                    )
                    LokiQuickActionButton(
                        icon = Icons.AutoMirrored.Filled.ReceiptLong,
                        label = "Add Expense",
                        onClick = { onNavigate(LokiDestination.FINANCE) }
                    )
                    LokiQuickActionButton(
                        icon = Icons.Default.AddAlert,
                        label = "Set Reminder",
                        onClick = { onNavigate(LokiDestination.CALENDAR) }
                    )
                    LokiQuickActionButton(
                        icon = Icons.Default.AutoAwesome,
                        label = "Ask Loki",
                        onClick = { onNavigate(LokiDestination.AGENT) }
                    )
                }
            }
        }

        // Metrics Overview
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LokiStatCard(
                    title = "Monthly Spend",
                    value = if (state.isEmpty) "₹0" else "₹56,830",
                    subtitle = if (state.isEmpty) "No transactions" else "${state.financeOverview.activeSubscriptionsCount} active subs",
                    icon = Icons.Default.AccountBalanceWallet,
                    accentColor = LokiTealPrimaryLight,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(LokiDestination.FINANCE) }
                )
                LokiStatCard(
                    title = "Upcoming Bills",
                    value = if (state.isEmpty) "₹0" else "₹17,909",
                    subtitle = if (state.isEmpty) "All settled" else "${state.financeOverview.pendingBillsCount} bills due soon",
                    icon = Icons.AutoMirrored.Filled.ReceiptLong,
                    accentColor = LokiAmberTertiaryLight,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(LokiDestination.FINANCE) }
                )
            }
        }

        // Empty state demonstration switch
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onToggleEmpty) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Toggle sample data",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (state.isEmpty) "Load Sample Data" else "View Empty State",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }

        if (state.isEmpty) {
            item {
                LokiEmptyState(
                    icon = Icons.Default.Folder,
                    title = "Your Life Vault is Empty",
                    description = "Import your first document (insurance, bill, lease) or ask Loki to organize your tasks.",
                    actionButtonText = "Import First Document",
                    onActionClick = { onNavigate(LokiDestination.DOCUMENTS) }
                )
            }
        } else {
            // Upcoming Deadlines & Reminders Section
            item {
                LokiSectionHeader(
                    title = "Upcoming Deadlines & Reminders",
                    actionText = "See all (${state.reminders.size})",
                    onActionClick = { onNavigate(LokiDestination.CALENDAR) }
                )
            }

            items(state.reminders) { reminder ->
                ReminderDashboardCard(reminder = reminder, onClick = { onNavigate(LokiDestination.CALENDAR) })
            }

            // Upcoming Bills Section
            item {
                Spacer(modifier = Modifier.height(4.dp))
                LokiSectionHeader(
                    title = "Upcoming Bills",
                    actionText = "Manage bills",
                    onActionClick = { onNavigate(LokiDestination.FINANCE) }
                )
            }

            items(state.bills) { bill ->
                BillDashboardCard(bill = bill, onClick = { onNavigate(LokiDestination.FINANCE) })
            }

            // Recently Stored Documents Section
            item {
                Spacer(modifier = Modifier.height(4.dp))
                LokiSectionHeader(
                    title = "Document Vault Snapshot",
                    actionText = "View vault (${state.documents.size})",
                    onActionClick = { onNavigate(LokiDestination.DOCUMENTS) }
                )
            }

            items(state.documents) { document ->
                DocumentDashboardCard(document = document, onClick = { onNavigate(LokiDestination.DOCUMENTS) })
            }
        }

        // Privacy Guarantee Footer Card
        item {
            Spacer(modifier = Modifier.height(8.dp))
            LokiCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Security",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Private by Architecture",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Documents and extracted records stay strictly in your local app storage. No remote servers, no cloud telemetry.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun LokiAgentPromptBanner(
    onPromptSelected: (String) -> Unit,
    onChatClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onChatClick() }
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "Loki AI",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Ask Loki Anything",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Local AI agent ready to search documents, plan bills & set tasks",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Suggested queries
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    PromptChip(text = "Find car insurance renewal", onClick = { onPromptSelected("Find my car insurance policy and check when it renews.") })
                }
                item {
                    PromptChip(text = "What bills are due this week?", onClick = { onPromptSelected("What bills are due this week?") })
                }
                item {
                    PromptChip(text = "Summarize recent expenses", onClick = { onPromptSelected("Review my recent expenses and show me where I could save money.") })
                }
            }
        }
    }
}

@Composable
private fun PromptChip(text: String, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
        ),
        modifier = Modifier.clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "✨ $text",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun ReminderDashboardCard(
    reminder: LokiReminder,
    onClick: () -> Unit
) {
    LokiCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = reminder.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Due: ${reminder.dueDateText}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    reminder.sourceDocumentTitle?.let { doc ->
                        Text(
                            text = "• Linked: $doc",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            val badgeColor = when (reminder.priority) {
                ReminderPriority.URGENT -> LokiErrorRed.copy(alpha = 0.2f)
                ReminderPriority.HIGH -> LokiWarningAmber.copy(alpha = 0.2f)
                ReminderPriority.NORMAL -> MaterialTheme.colorScheme.primaryContainer
            }
            val textBadgeColor = when (reminder.priority) {
                ReminderPriority.URGENT -> LokiErrorRed
                ReminderPriority.HIGH -> LokiWarningAmber
                ReminderPriority.NORMAL -> MaterialTheme.colorScheme.onPrimaryContainer
            }

            LokiBadge(
                text = if (reminder.daysRemaining <= 1) "Due Soon" else "In ${reminder.daysRemaining}d",
                containerColor = badgeColor,
                contentColor = textBadgeColor
            )
        }
    }
}

@Composable
private fun BillDashboardCard(
    bill: LokiBill,
    onClick: () -> Unit
) {
    LokiCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = bill.payee,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Due: ${bill.dueDateText} ${if (bill.isRecurring) "• Recurring" else ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "₹${"%,.2f".format(bill.amount)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                LokiBadge(
                    text = if (bill.daysRemaining == 1) "Due Tomorrow" else "Pending",
                    containerColor = if (bill.daysRemaining <= 1) LokiWarningAmber.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = if (bill.daysRemaining <= 1) LokiWarningAmber else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun DocumentDashboardCard(
    document: LokiDocument,
    onClick: () -> Unit
) {
    LokiCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(LokiPurpleVault.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Description,
                    contentDescription = null,
                    tint = LokiPurpleVault,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = document.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${document.category.displayName} • ${document.fileSize}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                document.extractedDate?.let { date ->
                    Text(
                        text = "Renewal / Due: $date",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            LokiBadge(
                text = document.status.name,
                containerColor = LokiSuccessGreen.copy(alpha = 0.15f),
                contentColor = LokiSuccessGreen
            )
        }
    }
}
