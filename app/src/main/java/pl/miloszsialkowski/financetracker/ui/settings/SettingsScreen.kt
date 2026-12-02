package pl.miloszsialkowski.financetracker.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import pl.miloszsialkowski.financetracker.data.AppTheme
import pl.miloszsialkowski.financetracker.data.UserPreferencesRepository
import pl.miloszsialkowski.financetracker.ui.navigation.AppBottomBar
import pl.miloszsialkowski.financetracker.ui.navigation.Routes
import pl.miloszsialkowski.financetracker.util.CsvExporter
import pl.miloszsialkowski.financetracker.util.FileUtils
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    email: String?,
    viewModel: SettingsViewModel,
    onNavigate: (String) -> Unit,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val userPreferences by viewModel.userPreferences.collectAsStateWithLifecycle()
    var pendingJson by remember { mutableStateOf<String?>(null) }
    var currencyDropdownExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { snackbarHostState.showSnackbar(it) }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    try {
                        CsvExporter.writeTo(context, uri, viewModel.createBackupJson())
                    } catch (e: Exception) {
                        false
                    }
                }
                snackbarHostState.showSnackbar(
                    if (ok) "Zapisano kopię zapasową" else "Nie udało się zapisać kopii"
                )
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val text = withContext(Dispatchers.IO) { FileUtils.readText(context, uri) }
                if (text == null) {
                    snackbarHostState.showSnackbar("Nie udało się odczytać pliku (lub jest zbyt duży)")
                } else {
                    pendingJson = text
                }
            }
        }
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Ustawienia") }) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = { AppBottomBar(Routes.SETTINGS, onNavigate) }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(horizontal = 16.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(Modifier.height(4.dp))

            // Card: App Theme
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Motyw aplikacji", style = MaterialTheme.typography.titleMedium)
                    AppTheme.entries.forEach { theme ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.setTheme(theme) }
                                .padding(vertical = 4.dp)
                        ) {
                            RadioButton(
                                selected = (userPreferences.theme == theme),
                                onClick = { viewModel.setTheme(theme) }
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(theme.label, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            // Card: Default Currency
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Domyślna waluta", style = MaterialTheme.typography.titleMedium)
                    Text("Wybierz walutę używaną w aplikacji:", style = MaterialTheme.typography.bodySmall)

                    ExposedDropdownMenuBox(
                        expanded = currencyDropdownExpanded,
                        onExpandedChange = { currencyDropdownExpanded = !currencyDropdownExpanded }
                    ) {
                        val currentLabel = UserPreferencesRepository.SUPPORTED_CURRENCIES
                            .firstOrNull { it.first == userPreferences.currency }?.second ?: userPreferences.currency

                        OutlinedTextField(
                            value = currentLabel,
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = currencyDropdownExpanded) },
                            modifier = Modifier
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = currencyDropdownExpanded,
                            onDismissRequest = { currencyDropdownExpanded = false }
                        ) {
                            UserPreferencesRepository.SUPPORTED_CURRENCIES.forEach { (code, label) ->
                                DropdownMenuItem(
                                    text = { Text(label) },
                                    onClick = {
                                        viewModel.setCurrency(code)
                                        currencyDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Card: Account
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Konto", style = MaterialTheme.typography.titleMedium)
                    Text("Zalogowano jako: ${email ?: "-"}")
                    OutlinedButton(onClick = onLogout) { Text("Wyloguj") }
                }
            }

            // Card: Backup
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Kopia zapasowa", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Dane są automatycznie synchronizowane z chmurą. Kopia zapasowa to dodatkowy " +
                                "plik, z którego możesz odtworzyć dane, np. po przypadkowym usunięciu.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                    Button(
                        onClick = { exportLauncher.launch("finanse_kopia_${LocalDate.now()}.json") },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Zapisz kopię zapasową") }
                    OutlinedButton(
                        onClick = { importLauncher.launch(arrayOf("*/*")) },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Przywróć z kopii") }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }

    pendingJson?.let { json ->
        AlertDialog(
            onDismissRequest = { pendingJson = null },
            title = { Text("Przywrócić dane z kopii?") },
            text = {
                Text(
                    "Dane z pliku zostaną dodane do konta, a istniejące wpisy o tych samych " +
                            "identyfikatorach nadpisane. Nic nie zostanie usunięte."
                )
            },
            confirmButton = {
                TextButton(onClick = { viewModel.restore(json); pendingJson = null }) { Text("Przywróć") }
            },
            dismissButton = { TextButton(onClick = { pendingJson = null }) { Text("Anuluj") } }
        )
    }
}
