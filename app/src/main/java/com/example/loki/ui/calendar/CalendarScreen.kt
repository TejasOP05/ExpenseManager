package com.example.loki.ui.calendar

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.loki.data.DefaultLokiRepository
import com.example.loki.data.LokiRepository
import com.example.loki.domain.model.LokiReminder
import com.example.loki.domain.model.ReminderPriority
import com.example.loki.theme.LokiErrorRed
import com.example.loki.theme.LokiSuccessGreen
import com.example.loki.theme.LokiWarningAmber
import com.example.loki.ui.components.LokiBadge
import com.example.loki.ui.components.LokiCard

@Composable
fun CalendarScreen(
    modifier: Modifier = Modifier,
    repository: LokiRepository = remember { DefaultLokiRepository() }
) {
    val reminders by repository.getReminders().collectAsState(initial = emptyList())
    var selectedFilter by remember { mutableStateOf("All") }
    val completedIds = remember { mutableStateListOf<String>() }

    val filters = listOf("All", "Due Soon", "High Priority", "Document Deadlines")

    val filteredReminders = reminders.filter { rem ->
        when (selectedFilter) {
            "Due Soon" -> rem.daysRemaining <= 3
            "High Priority" -> rem.priority == ReminderPriority.URGENT || rem.priority == ReminderPriority.HIGH
            "Document Deadlines" -> rem.sourceDocumentTitle != null
            else -> true
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // Calendar Schedule Banner
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Alarm,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Local Reminders & Deadlines",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Scheduled via Android AlarmManager without cloud sync",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Filter Tabs
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(filters) { filter ->
                    val isSelected = selectedFilter == filter
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                        ),
                        modifier = Modifier.clickable { selectedFilter = filter }
                    ) {
                        Text(
                            text = filter,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filteredReminders) { reminder ->
                    val isChecked = completedIds.contains(reminder.id)
                    CalendarReminderCard(
                        reminder = reminder,
                        isDone = isChecked,
                        onToggle = {
                            if (isChecked) completedIds.remove(reminder.id)
                            else completedIds.add(reminder.id)
                        }
                    )
                }
                item {
                    Spacer(modifier = Modifier.height(72.dp))
                }
            }
        }

        FloatingActionButton(
            onClick = { /* New Reminder form */ },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "Add Reminder")
                Text("New Reminder", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun CalendarReminderCard(
    reminder: LokiReminder,
    isDone: Boolean,
    onToggle: () -> Unit
) {
    LokiCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IconButton(onClick = onToggle, modifier = Modifier.size(28.dp)) {
                Icon(
                    imageVector = if (isDone) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                    contentDescription = "Toggle status",
                    tint = if (isDone) LokiSuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = reminder.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isDone) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f) else MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Due: ${reminder.dueDateText} • ${reminder.category}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                reminder.sourceDocumentTitle?.let { doc ->
                    Text(
                        text = "Document: $doc",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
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
                text = if (isDone) "Completed" else if (reminder.daysRemaining <= 1) "Tomorrow" else "${reminder.daysRemaining}d left",
                containerColor = if (isDone) LokiSuccessGreen.copy(alpha = 0.15f) else badgeColor,
                contentColor = if (isDone) LokiSuccessGreen else textBadgeColor
            )
        }
    }
}
