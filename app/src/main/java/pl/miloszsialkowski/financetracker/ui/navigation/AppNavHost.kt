package pl.miloszsialkowski.financetracker.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import pl.miloszsialkowski.financetracker.ui.home.AddTransactionScreen
import pl.miloszsialkowski.financetracker.ui.home.FinanceViewModel
import pl.miloszsialkowski.financetracker.ui.home.TransactionListScreen

object Routes {
    const val LIST = "transactions"
    const val ADD = "add_transaction"
}

@Composable
fun AppNavHost(viewModel: FinanceViewModel, onLogout: () -> Unit) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = Routes.LIST) {
        composable(Routes.LIST) {
            TransactionListScreen(
                viewModel = viewModel,
                onAddClick = { navController.navigate(Routes.ADD) },
                onLogout = onLogout
            )
        }
        composable(Routes.ADD) {
            AddTransactionScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
    }
}