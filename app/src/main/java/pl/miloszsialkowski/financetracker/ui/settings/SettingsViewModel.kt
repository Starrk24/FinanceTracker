package pl.miloszsialkowski.financetracker.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import pl.miloszsialkowski.financetracker.data.AppTheme
import pl.miloszsialkowski.financetracker.data.FinanceRepository
import pl.miloszsialkowski.financetracker.data.UserPreferences
import pl.miloszsialkowski.financetracker.data.UserPreferencesRepository
import pl.miloszsialkowski.financetracker.util.BackupFormatException
import pl.miloszsialkowski.financetracker.util.BackupJson

class SettingsViewModel @JvmOverloads constructor(
    application: Application,
    private val repository: FinanceRepository = FinanceRepository(),
    private val userPreferencesRepository: UserPreferencesRepository = UserPreferencesRepository(application)
) : AndroidViewModel(application) {

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    val userPreferences: StateFlow<UserPreferences> = userPreferencesRepository.userPreferencesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UserPreferences()
    )

    fun setTheme(theme: AppTheme) {
        viewModelScope.launch {
            userPreferencesRepository.updateTheme(theme)
        }
    }

    fun setCurrency(currency: String) {
        viewModelScope.launch {
            userPreferencesRepository.updateCurrency(currency)
        }
    }

    suspend fun createBackupJson(): String = BackupJson.encode(repository.loadBackupData())

    fun restore(json: String) {
        viewModelScope.launch {
            _busy.value = true
            try {
                val data = BackupJson.decode(json)
                val confirmed = withTimeoutOrNull(15_000) {
                    repository.restoreBackup(data)
                    true
                }
                _messages.emit(
                    if (confirmed == true) {
                        "Przywrócono: ${data.categories.size} kategorii, " +
                                "${data.transactions.size} transakcji, ${data.budgets.size} budżetów"
                    } else {
                        "Brak potwierdzenia z serwera. Dane zsynchronizują się po odzyskaniu połączenia"
                    }
                )
            } catch (e: BackupFormatException) {
                _messages.emit("Nieprawidłowy plik: ${e.message}")
            } catch (e: Exception) {
                _messages.emit("Nie udało się przywrócić danych")
            } finally {
                _busy.value = false
            }
        }
    }
}
