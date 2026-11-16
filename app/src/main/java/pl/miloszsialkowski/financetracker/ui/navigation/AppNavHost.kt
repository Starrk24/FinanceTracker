package pl.miloszsialkowski.financetracker.ui.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import pl.miloszsialkowski.financetracker.ui.home.BudgetsScreen
import pl.miloszsialkowski.financetracker.ui.home.CategoriesScreen
import pl.miloszsialkowski.financetracker.ui.home.FinanceViewModel
import pl.miloszsialkowski.financetracker.ui.home.ReportsScreen
import pl.miloszsialkowski.financetracker.ui.home.TransactionFormScreen
import pl.miloszsialkowski.financetracker.ui.home.TransactionListScreen
import pl.miloszsialkowski.financetracker.ui.settings.SettingsScreen
import pl.miloszsialkowski.financetracker.ui.settings.SettingsViewModel

object Routes {
    const val LIST = "transactions"
    const val ADD = "add_transaction"
    const val EDIT = "edit_transaction/{transactionId}"
    const val CATEGORIES = "categories"
    const val BUDGETS = "budgets"
    const val REPORTS = "reports"
    const val SETTINGS = "settings"
    fun edit(id: String) = "edit_transaction/$id"
}

@Composable
fun AppNavHost(viewModel: FinanceViewModel, userEmail: String?, onLogout: () -> Unit){
    val navController = rememberNavController()


    val navigateTopLevel: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(Routes.LIST)
            launchSingleTop = true
        }
    }

    NavHost(navController = navController, startDestination = Routes.LIST) {
        composable(Routes.LIST) {
            TransactionListScreen(
                viewModel = viewModel,
                onAddClick = { navController.navigate(Routes.ADD) },
                onEditClick = { id -> navController.navigate(Routes.edit(id)) },
                onNavigate = navigateTopLevel,
                onLogout = onLogout
            )
        }
        composable(Routes.CATEGORIES) {
            CategoriesScreen(viewModel = viewModel, onNavigate = navigateTopLevel)
        }

        composable(Routes.ADD) {
            TransactionFormScreen(
                viewModel = viewModel,
                transactionId = null,
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            route = Routes.EDIT,
            arguments = listOf(navArgument("transactionId") { type = NavType.StringType })
        ) { backStackEntry ->
            TransactionFormScreen(
                viewModel = viewModel,
                transactionId = backStackEntry.arguments?.getString("transactionId"),
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.BUDGETS) {
            BudgetsScreen(viewModel = viewModel, onNavigate = navigateTopLevel)
        }

        composable(Routes.REPORTS) {
            ReportsScreen(viewModel = viewModel, onNavigate = navigateTopLevel)
        }

        composable(Routes.SETTINGS) {
            val settingsViewModel: SettingsViewModel = viewModel()
            SettingsScreen(
                email = userEmail,
                viewModel = settingsViewModel,
                onNavigate = navigateTopLevel,
                onLogout = onLogout
            )
        }
    }
}