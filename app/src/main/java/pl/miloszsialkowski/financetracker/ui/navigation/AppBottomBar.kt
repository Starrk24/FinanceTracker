package pl.miloszsialkowski.financetracker.ui.navigation


import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable


@Composable
fun AppBottomBar(selectedRoute: String, onNavigate: (String) -> Unit) {
    NavigationBar {
        NavigationBarItem(
            selected = selectedRoute == Routes.LIST,
            onClick = { onNavigate(Routes.LIST) },
            icon = {},
            label = { Text("Transakcje") }
        )
        NavigationBarItem(
            selected = selectedRoute == Routes.CATEGORIES,
            onClick = { onNavigate(Routes.CATEGORIES) },
            icon = {},
            label = { Text("Kategorie") }
        )
        NavigationBarItem(
            selected = selectedRoute == Routes.BUDGETS,
            onClick = { onNavigate(Routes.BUDGETS) },
            icon = {},
            label = { Text("Budżety") }
        )
        NavigationBarItem(
            selected = selectedRoute == Routes.REPORTS,
            onClick = { onNavigate(Routes.REPORTS) },
            icon = {},
            label = { Text("Raporty") }
        )
        NavigationBarItem(
            selected = selectedRoute == Routes.SETTINGS,
            onClick = { onNavigate(Routes.SETTINGS) },
            icon = {},
            label = { Text("Ustawienia") }
        )
    }
}