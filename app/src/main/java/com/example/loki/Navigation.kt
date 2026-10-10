package com.example.loki

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.loki.ui.agent.LokiAgentScreen
import com.example.loki.ui.calendar.CalendarScreen
import com.example.loki.ui.components.LokiTopAppBar
import com.example.loki.ui.documents.DocumentsScreen
import com.example.loki.ui.finance.FinanceScreen
import com.example.loki.ui.home.HomeScreen
import com.example.loki.ui.navigation.LokiDestination
import com.example.loki.ui.statistics.StatisticsScreen

@Composable
fun MainNavigation() {
    var currentDestination by remember { mutableStateOf(LokiDestination.HOME) }
    var activeAgentPrompt by remember { mutableStateOf<String?>(null) }
    var showStatistics by remember { mutableStateOf(false) }

    BackHandler(enabled = showStatistics) {
        showStatistics = false
    }

    Scaffold(
        topBar = {
            LokiTopAppBar(
                title = if (showStatistics) "Advanced Statistics" else when (currentDestination) {
                    LokiDestination.HOME -> "Loki"
                    LokiDestination.DOCUMENTS -> "Document Vault"
                    LokiDestination.FINANCE -> "Finance Manager"
                    LokiDestination.CALENDAR -> "Calendar & Deadlines"
                    LokiDestination.AGENT -> "Finance Assistant"
                },
                subtitle = if (showStatistics) "Spending Analytics" else when (currentDestination) {
                    LokiDestination.HOME -> "Personal Life Assistant"
                    LokiDestination.DOCUMENTS -> "Secure Local Storage"
                    LokiDestination.FINANCE -> "Deterministic Budgeting"
                    LokiDestination.CALENDAR -> "Local Reminders & Alarms"
                    LokiDestination.AGENT -> "Intelligent Ledger Querying"
                }
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                LokiDestination.values().forEach { destination ->
                    val isSelected = currentDestination == destination && !showStatistics
                    NavigationBarItem(
                        selected = isSelected,
                        onClick = {
                            currentDestination = destination
                            showStatistics = false
                        },
                        icon = {
                            Icon(
                                imageVector = destination.icon,
                                contentDescription = destination.contentDescription
                            )
                        },
                        label = {
                            Text(text = destination.title)
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (showStatistics) {
                StatisticsScreen()
            } else {
                Crossfade(
                    targetState = currentDestination,
                    label = "navigation_transition"
                ) { destination ->
                    when (destination) {
                        LokiDestination.HOME -> {
                            HomeScreen(
                                onNavigate = { target -> currentDestination = target },
                                onQuickPrompt = { prompt -> activeAgentPrompt = prompt }
                            )
                        }
                        LokiDestination.DOCUMENTS -> {
                            DocumentsScreen()
                        }
                        LokiDestination.FINANCE -> {
                            FinanceScreen(
                                onNavigateToStatistics = { showStatistics = true }
                            )
                        }
                        LokiDestination.CALENDAR -> {
                            CalendarScreen()
                        }
                        LokiDestination.AGENT -> {
                            LokiAgentScreen(initialPrompt = activeAgentPrompt)
                        }
                    }
                }
            }
        }
    }
}
