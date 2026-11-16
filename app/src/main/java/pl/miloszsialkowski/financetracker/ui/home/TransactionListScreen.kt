package pl.miloszsialkowski.financetracker.ui.home

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import pl.miloszsialkowski.financetracker.domain.FinanceTransaction
import pl.miloszsialkowski.financetracker.domain.TransactionType
import pl.miloszsialkowski.financetracker.ui.navigation.AppBottomBar
import pl.miloszsialkowski.financetracker.ui.navigation.Routes
import pl.miloszsialkowski.financetracker.util.CsvExporter
import pl.miloszsialkowski.financetracker.util.formatCents
import pl.miloszsialkowski.financetracker.util.formatDate
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionListScreen(
    viewModel: FinanceViewModel,
    onAddClick: () -> Unit,
    onEditClick: (String) -> Unit,
    onNavigate: (String) -> Unit,
    onLogout: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val categoryNames = remember(state.categories) { state.categories.associate { it.id to it.name } }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            val csv = CsvExporter.build(state.transactions, categoryNames)
            val count = state.transactions.size
            scope.launch {
                val ok = withContext(Dispatchers.IO) { CsvExporter.writeTo(context, uri, csv) }
                snackbarHostState.showSnackbar(
                    if (ok) "Wyeksportowano transakcji: $count" else "Nie udało się zapisać pliku"
                )
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Moje finanse") },
                actions = {
                    TextButton(
                        onClick = { exportLauncher.launch("transakcje_${LocalDate.now()}.csv") },
                        enabled = state.transactions.isNotEmpty()
                    ) { Text("CSV") }
                    TextButton(onClick = onLogout) { Text("Wyloguj") }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddClick) {
                Text("+", style = MaterialTheme.typography.headlineSmall)
            }
        },
        bottomBar = { AppBottomBar(Routes.LIST, onNavigate) },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item { SummaryCard(state) }
            item { FilterPanel(state, viewModel) }
            if (state.transactions.isEmpty()) {
                item {
                    Text(
                        if (state.filter.isActive) "Brak wyników dla wybranych filtrów"
                        else "Brak transakcji. Dodaj pierwszą przyciskiem +"
                    )
                }
            }
            items(state.transactions, key = { it.id }) { transaction ->
                TransactionRow(
                    transaction = transaction,
                    categoryName = categoryNames[transaction.categoryId] ?: "Bez kategorii",
                    onClick = { onEditClick(transaction.id) },
                    onDelete = { viewModel.deleteTransaction(transaction.id) }
                )
            }
        }
    }
}

@Composable
private fun SummaryCard(state: HomeUiState) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(
                if (state.filter.isActive) "Saldo (wyniki filtrowania)" else "Saldo",
                style = MaterialTheme.typography.labelMedium
            )
            Text(formatCents(state.balanceCents), style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Przychody: ${formatCents(state.incomeCents)}")
                Text("Wydatki: ${formatCents(state.expenseCents)}")
            }
        }
    }
}

@Composable
private fun TransactionRow(
    transaction: FinanceTransaction,
    categoryName: String,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val isIncome = transaction.type == TransactionType.INCOME
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(categoryName, style = MaterialTheme.typography.titleMedium)
                val details = listOfNotNull(formatDate(transaction.date), transaction.note.takeIf { it.isNotBlank() })
                Text(details.joinToString(" · "), style = MaterialTheme.typography.bodySmall)
            }
            Text(
                text = (if (isIncome) "+" else "−") + formatCents(transaction.amountCents),
                color = if (isIncome) Color(0xFF2E7D32) else MaterialTheme.colorScheme.error
            )
            TextButton(onClick = onDelete) { Text("Usuń") }
        }
    }
}