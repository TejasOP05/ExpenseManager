package com.example.loki.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.loki.LokiApplication
import com.example.loki.data.local.EventEntity
import com.example.loki.theme.LokiErrorRed
import com.example.loki.theme.LokiSuccessGreen
import com.example.loki.theme.LokiWarningAmber
import com.example.loki.ui.components.LokiBadge
import com.example.loki.ui.components.LokiCard
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CalendarScreen(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val repository = (context.applicationContext as LokiApplication).repository

    val viewModel: EventViewModel = viewModel(
        factory = object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                @Suppress("UNCHECKED_CAST")
                return EventViewModel(repository) as T
            }
        }
    )

    val events by viewModel.allEvents.collectAsState()
    var selectedFilter by remember { mutableStateOf("All") }
    val completedIds = remember { mutableStateListOf<Long>() }

    val filters = listOf("All", "Due Soon", "Document Deadlines")

    val now = System.currentTimeMillis()
    val threeDaysMillis = 3L * 24 * 60 * 60 * 1000

    val filteredEvents = events.filter { ev ->
        when (selectedFilter) {
            "Due Soon" -> (ev.startTimeMillis - now) in 0..threeDaysMillis
            "Document Deadlines" -> ev.linkedDocumentId != null
            else -> true
        }
    }.sortedBy { it.startTimeMillis }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))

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
                            text = "Scheduled locally using WorkManager",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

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
                items(filteredEvents, key = { it.id }) { event ->
                    val isChecked = completedIds.contains(event.id)
                    CalendarReminderCard(
                        event = event,
                        isDone = isChecked,
                        onToggle = {
                            if (isChecked) completedIds.remove(event.id)
                            else completedIds.add(event.id)
                        },
                        onDelete = { viewModel.deleteEvent(event) }
                    )
                }
                item {
                    Spacer(modifier = Modifier.height(72.dp))
                }
            }
        }

        var showAddDialog by remember { mutableStateOf(false) }

        if (showAddDialog) {
            AddEventDialog(
                onDismiss = { showAddDialog = false },
                onSave = { title, desc, time, loc, reminderMins ->
                    viewModel.saveEvent(
                        title = title,
                        description = desc,
                        startTimeMillis = time,
                        endTimeMillis = null,
                        location = loc,
                        reminderMinutesBefore = reminderMins,
                        recurrenceRule = null
                    )
                    showAddDialog = false
                }
            )
        }

        FloatingActionButton(
            onClick = { showAddDialog = true },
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
    event: EventEntity,
    isDone: Boolean,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    val df = SimpleDateFormat("MMM dd, yyyy h:mm a", Locale.getDefault())
    val dueDateText = df.format(Date(event.startTimeMillis))

    val now = System.currentTimeMillis()
    val diff = event.startTimeMillis - now
    val daysRemaining = (diff / (1000 * 60 * 60 * 24)).toInt()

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
                    text = event.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isDone) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f) else MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Due: $dueDateText",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!event.location.isNullOrEmpty()) {
                    Text(
                        text = "Location: ${event.location}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                val badgeColor = if (daysRemaining < 0) LokiErrorRed.copy(alpha = 0.2f)
                else if (daysRemaining <= 1) LokiWarningAmber.copy(alpha = 0.2f)
                else MaterialTheme.colorScheme.primaryContainer

                val textBadgeColor = if (daysRemaining < 0) LokiErrorRed
                else if (daysRemaining <= 1) LokiWarningAmber
                else MaterialTheme.colorScheme.onPrimaryContainer

                val badgeText = if (isDone) "Completed" else if (daysRemaining < 0) "Overdue" else if (daysRemaining == 0) "Today" else if (daysRemaining == 1) "Tomorrow" else "${daysRemaining}d left"

                LokiBadge(
                    text = badgeText,
                    containerColor = if (isDone) LokiSuccessGreen.copy(alpha = 0.15f) else badgeColor,
                    contentColor = if (isDone) LokiSuccessGreen else textBadgeColor
                )
                
                IconButton(onClick = onDelete, modifier = Modifier.size(24.dp)) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete event",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
fun AddEventDialog(
    onDismiss: () -> Unit,
    onSave: (String, String?, Long, String?, Int?) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var reminderMinutesStr by remember { mutableStateOf("10") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Reminder") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (Optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text("Location (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = reminderMinutesStr,
                    onValueChange = { reminderMinutesStr = it },
                    label = { Text("Reminder (Minutes before)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val mins = reminderMinutesStr.toIntOrNull()
                    val time = System.currentTimeMillis() + 60000 * 5 // Demo: set 5 minutes from now
                    onSave(title, description.ifEmpty { null }, time, location.ifEmpty { null }, mins)
                },
                enabled = title.isNotBlank()
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
