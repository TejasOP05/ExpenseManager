package com.example.loki.ui.navigation

// Navigation routes for Loki Finance
sealed class LokiRoute(val route: String) {
    data object Home : LokiRoute("home")
    data object StatementImport : LokiRoute("statement_import")
    data object Categorize : LokiRoute("categorize")
    data object Transactions : LokiRoute("transactions")
    data object Analysis : LokiRoute("analysis")
    data object Categories : LokiRoute("categories")
    data object AddTransaction : LokiRoute("add_transaction")
}
