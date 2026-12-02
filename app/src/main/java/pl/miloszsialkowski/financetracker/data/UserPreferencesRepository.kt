package pl.miloszsialkowski.financetracker.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class AppTheme(val label: String) {
    SYSTEM("Systemowy"),
    LIGHT("Jasny"),
    DARK("Ciemny")
}

data class UserPreferences(
    val theme: AppTheme = AppTheme.SYSTEM,
    val currency: String = "PLN"
)

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_preferences")

class UserPreferencesRepository(private val context: Context) {

    private object PreferenceKeys {
        val APP_THEME = stringPreferencesKey("app_theme")
        val DEFAULT_CURRENCY = stringPreferencesKey("default_currency")
    }

    val userPreferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { preferences ->
        val themeString = preferences[PreferenceKeys.APP_THEME] ?: AppTheme.SYSTEM.name
        val theme = try {
            AppTheme.valueOf(themeString)
        } catch (_: Exception) {
            AppTheme.SYSTEM
        }
        val currency = preferences[PreferenceKeys.DEFAULT_CURRENCY] ?: "PLN"
        UserPreferences(theme = theme, currency = currency)
    }

    suspend fun updateTheme(theme: AppTheme) {
        context.dataStore.edit { preferences ->
            preferences[PreferenceKeys.APP_THEME] = theme.name
        }
    }

    suspend fun updateCurrency(currency: String) {
        context.dataStore.edit { preferences ->
            preferences[PreferenceKeys.DEFAULT_CURRENCY] = currency
        }
    }

    companion object {
        val SUPPORTED_CURRENCIES = listOf(
            "PLN" to "Złoty polski (PLN)",
            "EUR" to "Euro (EUR)",
            "USD" to "Dolar amerykański (USD)",
            "GBP" to "Funt brytyjski (GBP)"
        )
    }
}
