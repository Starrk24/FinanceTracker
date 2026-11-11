package pl.miloszsialkowski.financetracker.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pl.miloszsialkowski.financetracker.domain.Category
import pl.miloszsialkowski.financetracker.ui.navigation.AppBottomBar
import pl.miloszsialkowski.financetracker.ui.navigation.Routes

private val palette = listOf(
    "#FF7043", "#42A5F5", "#AB47BC", "#FFCA28",
    "#EF5350", "#66BB6A", "#78909C", "#26A69A"
)

private fun parseColor(hex: String) = Color(android.graphics.Color.parseColor(hex))

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoriesScreen(viewModel: FinanceViewModel, onNavigate: (String) -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var showDialog by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Category?>(null) }
    var toDelete by remember { mutableStateOf<Category?>(null) }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { snackbarHostState.showSnackbar(it) }
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Kategorie") }) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = { AppBottomBar(Routes.CATEGORIES, onNavigate) },
        floatingActionButton = {
            FloatingActionButton(onClick = { editing = null; showDialog = true }) {
                Text("+", style = MaterialTheme.typography.headlineSmall)
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(state.categories, key = { it.id }) { category ->
                Card(
                    onClick = { editing = category; showDialog = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(24.dp).clip(CircleShape)
                                .background(parseColor(category.colorHex))
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(category.name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                        TextButton(onClick = { toDelete = category }) { Text("Usuń") }
                    }
                }
            }
        }
    }

    if (showDialog) {
        CategoryDialog(
            initial = editing,
            onDismiss = { showDialog = false },
            onSave = { viewModel.saveCategory(it); showDialog = false }
        )
    }

    toDelete?.let { category ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("Usunąć kategorię?") },
            text = { Text("Kategoria „${category.name}” zostanie usunięta.") },
            confirmButton = {
                TextButton(onClick = { viewModel.deleteCategory(category.id); toDelete = null }) {
                    Text("Usuń")
                }
            },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Anuluj") } }
        )
    }
}

@Composable
private fun CategoryDialog(
    initial: Category?,
    onDismiss: () -> Unit,
    onSave: (Category) -> Unit
) {
    var name by rememberSaveable { mutableStateOf(initial?.name ?: "") }
    var colorHex by rememberSaveable { mutableStateOf(initial?.colorHex ?: palette.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Nowa kategoria" else "Edytuj kategorię") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nazwa") },
                    singleLine = true
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    palette.forEach { hex ->
                        Box(
                            Modifier.size(36.dp).clip(CircleShape)
                                .background(parseColor(hex))
                                .border(
                                    width = if (hex == colorHex) 3.dp else 0.dp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    shape = CircleShape
                                )
                                .clickable { colorHex = hex }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = {
                    onSave((initial ?: Category()).copy(name = name.trim(), colorHex = colorHex))
                }
            ) { Text("Zapisz") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Anuluj") } }
    )
}