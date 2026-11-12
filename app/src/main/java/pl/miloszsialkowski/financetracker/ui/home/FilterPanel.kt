package pl.miloszsialkowski.financetracker.ui.home

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import pl.miloszsialkowski.financetracker.domain.TransactionType
import pl.miloszsialkowski.financetracker.util.formatDate
import pl.miloszsialkowski.financetracker.util.millisToEpochDay
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilterPanel(state: HomeUiState, viewModel: FinanceViewModel) {
    val filter = state.filter
    var query by rememberSaveable { mutableStateOf(filter.query) }
    var expanded by rememberSaveable { mutableStateOf(false) }
    var showRangePicker by rememberSaveable { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it; viewModel.setQuery(it) },
            label = { Text("Szukaj (opis lub kategoria)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { expanded = !expanded }) {
                Text(if (expanded) "Ukryj filtry" else "Filtry")
            }
            if (filter.isActive) {
                TextButton(onClick = { query = ""; viewModel.clearFilters() }) { Text("Wyczyść") }
            }
            Spacer(Modifier.weight(1f))
            Text("${state.transactions.size} z ${state.totalCount}",
                style = MaterialTheme.typography.bodySmall)
        }

        if (expanded) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = filter.type == null,
                    onClick = { viewModel.setTypeFilter(null) },
                    label = { Text("Wszystko") }
                )
                FilterChip(
                    selected = filter.type == TransactionType.EXPENSE,
                    onClick = { viewModel.setTypeFilter(TransactionType.EXPENSE) },
                    label = { Text("Wydatki") }
                )
                FilterChip(
                    selected = filter.type == TransactionType.INCOME,
                    onClick = { viewModel.setTypeFilter(TransactionType.INCOME) },
                    label = { Text("Przychody") }
                )
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = filter.categoryId == null,
                    onClick = { viewModel.setCategoryFilter(null) },
                    label = { Text("Wszystkie kategorie") }
                )
                state.categories.forEach { category ->
                    FilterChip(
                        selected = filter.categoryId == category.id,
                        onClick = {
                            viewModel.setCategoryFilter(
                                if (filter.categoryId == category.id) null else category.id
                            )
                        },
                        label = { Text(category.name) }
                    )
                }
            }

            OutlinedButton(
                onClick = { showRangePicker = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                val from = filter.fromEpochDay?.let { formatDate(LocalDate.ofEpochDay(it)) }
                val to = filter.toEpochDay?.let { formatDate(LocalDate.ofEpochDay(it)) }
                Text(
                    if (from == null && to == null) "Zakres dat: dowolny"
                    else "Zakres: ${from ?: "…"} – ${to ?: "…"}"
                )
            }
        }
    }

    if (showRangePicker) {
        val pickerState = rememberDateRangePickerState()
        DatePickerDialog(
            onDismissRequest = { showRangePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val from = pickerState.selectedStartDateMillis?.let { millisToEpochDay(it) }
                    val to = pickerState.selectedEndDateMillis?.let { millisToEpochDay(it) }
                    viewModel.setDateRange(from, to ?: from)
                    showRangePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        viewModel.setDateRange(null, null)
                        showRangePicker = false
                    }) { Text("Wyczyść zakres") }
                    TextButton(onClick = { showRangePicker = false }) { Text("Anuluj") }
                }
            }
        ) {
            DateRangePicker(state = pickerState, modifier = Modifier.height(500.dp))
        }
    }
}