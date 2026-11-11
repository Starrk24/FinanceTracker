package pl.miloszsialkowski.financetracker.ui.home

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pl.miloszsialkowski.financetracker.domain.FinanceTransaction
import pl.miloszsialkowski.financetracker.domain.TransactionType
import pl.miloszsialkowski.financetracker.util.centsToInput
import pl.miloszsialkowski.financetracker.util.formatDate
import pl.miloszsialkowski.financetracker.util.parseToCents
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionFormScreen(
    viewModel: FinanceViewModel,
    transactionId: String?,          // null = dodawanie, wartość = edycja
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val existing = remember(transactionId) {
        state.transactions.find { it.id == transactionId }
    }

    var type by rememberSaveable { mutableStateOf(existing?.type ?: TransactionType.EXPENSE) }
    var amount by rememberSaveable { mutableStateOf(existing?.let { centsToInput(it.amountCents) } ?: "") }
    var note by rememberSaveable { mutableStateOf(existing?.note ?: "") }
    var categoryId by rememberSaveable { mutableStateOf(existing?.categoryId) }
    var dateEpochDay by rememberSaveable {
        mutableLongStateOf(existing?.dateEpochDay ?: LocalDate.now().toEpochDay())
    }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (existing != null) "Edytuj transakcję" else "Nowa transakcja") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Wstecz") } }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = type == TransactionType.EXPENSE,
                    onClick = { type = TransactionType.EXPENSE },
                    label = { Text("Wydatek") }
                )
                FilterChip(
                    selected = type == TransactionType.INCOME,
                    onClick = { type = TransactionType.INCOME },
                    label = { Text("Przychód") }
                )
            }

            OutlinedTextField(
                value = amount,
                onValueChange = { amount = it; error = null },
                label = { Text("Kwota (zł)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedButton(
                onClick = { showDatePicker = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Data: " + formatDate(LocalDate.ofEpochDay(dateEpochDay)))
            }

            Text("Kategoria", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.categories.forEach { category ->
                    FilterChip(
                        selected = categoryId == category.id,
                        onClick = { categoryId = category.id; error = null },
                        label = { Text(category.name) }
                    )
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Opis (opcjonalnie)") },
                modifier = Modifier.fillMaxWidth()
            )

            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

            Button(
                onClick = {
                    val cents = parseToCents(amount)
                    val selectedCategory = categoryId
                    when {
                        cents == null -> error = "Podaj poprawną kwotę (maksymalnie 2 miejsca po przecinku)"
                        selectedCategory == null -> error = "Wybierz kategorię"
                        else -> {
                            val toSave = (existing ?: FinanceTransaction()).copy(
                                amountCents = cents,
                                type = type,
                                dateEpochDay = dateEpochDay,
                                note = note.trim(),
                                categoryId = selectedCategory
                            )
                            viewModel.saveTransaction(toSave)
                            onBack()
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Zapisz") }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = LocalDate.ofEpochDay(dateEpochDay)
                .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        dateEpochDay = Instant.ofEpochMilli(millis)
                            .atZone(ZoneOffset.UTC).toLocalDate().toEpochDay()
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Anuluj") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}