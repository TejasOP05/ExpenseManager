package com.example.loki

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.loki.data.CategoryRepository
import com.example.loki.data.LokiRepository
import com.example.loki.data.local.LokiDatabase
import com.example.loki.domain.model.Category
import com.example.loki.theme.LokiTheme
import com.example.loki.ui.category.CategoryManagementScreen
import com.example.loki.ui.category.CategoryViewModel
import com.example.loki.ui.finance.FinanceViewModel
import com.example.loki.ui.finance.StatementImportScreen
import com.example.loki.ui.finance.TransactionsScreen
import com.example.loki.ui.finance.TransactionsViewModel
import com.example.loki.ui.home.HomeScreen
import com.example.loki.ui.home.HomeViewModel
import com.example.loki.ui.settings.SettingsScreen
import com.example.loki.ui.statistics.AnalysisScreen
import com.example.loki.ui.statistics.AnalysisViewModel

class MainActivity : ComponentActivity() {
    private val repository: LokiRepository by lazy { LokiApplication.getRepository(this) }
    private val financeViewModel: FinanceViewModel by viewModels { FinanceViewModel.Factory(repository, this) }
    private val homeViewModel: HomeViewModel by viewModels { HomeViewModel.Factory(repository) }
    private val transactionsViewModel: TransactionsViewModel by viewModels { TransactionsViewModel.Factory(repository) }
    private val analysisViewModel: AnalysisViewModel by viewModels { AnalysisViewModel.Factory(repository) }
    private val categoryRepository: CategoryRepository by lazy { CategoryRepository(repository) }
    private val categoryViewModel: CategoryViewModel by viewModels { CategoryViewModel.Factory(categoryRepository) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            LokiTheme {
                Surface(
                    modifier = androidx.compose.ui.Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    val navController = rememberNavController()
                    AppNavHost(
                        navController = navController,
                        repository = repository,
                        financeViewModel = financeViewModel,
                        homeViewModel = homeViewModel,
                        transactionsViewModel = transactionsViewModel,
                        analysisViewModel = analysisViewModel,
                        categoryViewModel = categoryViewModel
                    )
                }
            }
        }
    }
}

@Composable
fun AppNavHost(
    navController: NavHostController,
    repository: LokiRepository,
    financeViewModel: FinanceViewModel,
    homeViewModel: HomeViewModel,
    transactionsViewModel: TransactionsViewModel,
    analysisViewModel: AnalysisViewModel,
    categoryViewModel: CategoryViewModel
) {
    val categories by repository.getAllCategories().collectAsStateWithLifecycle(Category.defaultCategories())

    NavHost(
        navController = navController,
        startDestination = "home",
        enterTransition = { androidx.compose.animation.EnterTransition.None },
        exitTransition = { androidx.compose.animation.ExitTransition.None },
        popEnterTransition = { androidx.compose.animation.EnterTransition.None },
        popExitTransition = { androidx.compose.animation.ExitTransition.None }
    ) {
        composable("home") {
            HomeScreen(
                viewModel = homeViewModel,
                financeViewModel = financeViewModel,
                repository = repository,
                categories = categories,
                onNavigateToImport = { navController.navigate("statement_import") },
                onNavigateToTransactions = { navController.navigate("transactions") },
                onNavigateToAnalysis = { navController.navigate("analysis") },
                onNavigateToSettings = { navController.navigate("settings") },
                onNavigateToCategories = { navController.navigate("categories") }
            )
        }
        composable("statement_import") {
            StatementImportScreen(
                viewModel = financeViewModel,
                categories = categories,
                onBack = { navController.popBackStack() },
                onImportComplete = { _ ->
                    homeViewModel.refresh()
                    navController.navigate("transactions") {
                        popUpTo("home")
                    }
                },
                onViewTransactions = {
                    homeViewModel.refresh()
                    navController.navigate("transactions") {
                        popUpTo("home")
                    }
                }
            )
        }
        composable("transactions") {
            TransactionsScreen(
                viewModel = transactionsViewModel,
                repository = repository,
                categories = categories,
                onBack = { navController.popBackStack() },
                onNavigateToImport = { navController.navigate("statement_import") },
                onAddTransaction = { /* TODO */ }
            )
        }
        composable("analysis") {
            AnalysisScreen(
                viewModel = analysisViewModel,
                categories = categories,
                onBack = { navController.popBackStack() }
            )
        }
        composable("categories") {
            CategoryManagementScreen(
                viewModel = categoryViewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable("settings") {
            SettingsScreen(
                onBack = { navController.popBackStack() },
                onNavigateToCategories = { navController.navigate("categories") },
                onNavigateToImport = { navController.navigate("statement_import") },
                repository = repository,
                onDataCleared = {
                    homeViewModel.refresh()
                }
            )
        }
    }
}