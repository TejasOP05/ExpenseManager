package com.example.loki.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Home
import androidx.compose.ui.graphics.vector.ImageVector

enum class LokiDestination(
    val title: String,
    val icon: ImageVector,
    val contentDescription: String
) {
    HOME("Home", Icons.Default.Home, "Home Dashboard"),
    DOCUMENTS("Documents", Icons.Default.Description, "Document Vault"),
    FINANCE("Finance", Icons.Default.AccountBalanceWallet, "Finance Manager"),
    CALENDAR("Calendar", Icons.Default.DateRange, "Calendar & Reminders"),
    AGENT("Loki AI", Icons.Default.AutoAwesome, "Loki AI Assistant")
}
