package pl.miloszsialkowski.financetracker.ui.home

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pl.miloszsialkowski.financetracker.ui.navigation.AppBottomBar
import pl.miloszsialkowski.financetracker.ui.navigation.Routes
import pl.miloszsialkowski.financetracker.util.centsToInput
import pl.miloszsialkowski.financetracker.util.formatCents
import pl.miloszsialkowski.financetracker.util.formatMonth
import pl.miloszsialkowski.financetracker.util.parseToCents

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetsScreen(viewModel: FinanceViewModel, onNavigate: (String) -> Unit) {
    val state by viewModel.budgetState.collectAsStateWithLifecycle()
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedItem = state.items.find { it.category.id == selectedId }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Budżety") }) },
        bottomBar = { AppBottomBar(Routes.BUDGETS, onNavigate) }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = viewModel::previousMonth) { Text("‹") }
                Text(formatMonth(state.month), style = MaterialTheme.typography.titleLarge)
                TextButton(onClick = viewModel::nextMonth) { Text("›") }
            }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(state.items, key = { it.category.id }) { item ->
                    BudgetRow(item, onClick = { selectedId = item.category.id })
                }
            }
        }
    }

    selectedItem?.let { item ->
        LimitDialog(
            item = item,
            onDismiss = { selectedId = null },
            onSave = { cents -> viewModel.setBudget(item.category.id, cents); selectedId = null },
            onRemove = { viewModel.removeBudget(item.category.id); selectedId = null }
        )
    }
}

@Composable
private fun BudgetRow(item: BudgetItem, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Text(item.category.name, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))

            if (item.limitCents == null) {
                Text("Wydano: ${formatCents(item.spentCents)} · brak limitu (kliknij, aby ustawić)",
                    style = MaterialTheme.typography.bodySmall)
            } else {
                val color = if (item.isExceeded) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.primary
                LinearProgressIndicator(
                    progress = { item.progress.coerceIn(0f, 1f) },
                    color = color,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(4.dp))
                Text("${formatCents(item.spentCents)} z ${formatCents(item.limitCents)}",
                    style = MaterialTheme.typography.bodySmall)
                when {
                    item.isExceeded -> Text(
                        "Przekroczono o ${formatCents(item.spentCents - item.limitCents)}",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                    item.progress >= 0.8f -> Text(
                        "Zbliżasz się do limitu",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

@Composable
private fun LimitDialog(
    item: BudgetItem,
    onDismiss: () -> Unit,
    onSave: (Long) -> Unit,
    onRemove: () -> Unit
) {
    var input by rememberSaveable { mutableStateOf(item.limitCents?.let { centsToInput(it) } ?: "") }
    var error by rememberSaveable { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Limit: ${item.category.name}") },
        text = {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it; error = false },
                label = { Text("Limit miesięczny (zł)") },
                singleLine = true,
                isError = error,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )
        },
        confirmButton = {
            TextButton(onClick = {
                val cents = parseToCents(input)
                if (cents == null) error = true else onSave(cents)
            }) { Text("Zapisz") }
        },
        dismissButton = {
            Row {
                if (item.limitCents != null) TextButton(onClick = onRemove) { Text("Usuń limit") }
                TextButton(onClick = onDismiss) { Text("Anuluj") }
            }
        }
    )
}