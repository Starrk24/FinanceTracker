package pl.miloszsialkowski.financetracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.miloszsialkowski.financetracker.ui.auth.AuthScreen
import pl.miloszsialkowski.financetracker.ui.auth.AuthViewModel
import pl.miloszsialkowski.financetracker.ui.home.HomeScreen
import pl.miloszsialkowski.financetracker.ui.theme.FinanceTrackerTheme
import androidx.compose.runtime.*
import pl.miloszsialkowski.financetracker.ui.home.FinanceViewModel
import pl.miloszsialkowski.financetracker.ui.navigation.AppNavHost

import androidx.compose.foundation.isSystemInDarkTheme
import pl.miloszsialkowski.financetracker.data.AppTheme
import pl.miloszsialkowski.financetracker.data.UserPreferences
import pl.miloszsialkowski.financetracker.data.UserPreferencesRepository

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val userPreferencesRepository = remember { UserPreferencesRepository(applicationContext) }
            val userPreferences by userPreferencesRepository.userPreferencesFlow.collectAsStateWithLifecycle(
                initialValue = UserPreferences()
            )

            val darkTheme = when (userPreferences.theme) {
                AppTheme.SYSTEM -> isSystemInDarkTheme()
                AppTheme.LIGHT -> false
                AppTheme.DARK -> true
            }

            FinanceTrackerTheme(darkTheme = darkTheme) {
                val authViewModel: AuthViewModel = viewModel()
                val user by authViewModel.user.collectAsStateWithLifecycle()

                Surface(modifier = Modifier.fillMaxSize()) {
                    val currentUser = user
                    if (currentUser == null) {
                        AuthScreen(authViewModel)
                    } else {
                        val financeViewModel: FinanceViewModel = viewModel(key = currentUser.uid)
                        AppNavHost(
                            viewModel = financeViewModel,
                            userEmail = currentUser.email,
                            onLogout = authViewModel::logout
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(
        text = "Hello $name!",
        modifier = modifier
    )
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    FinanceTrackerTheme {
        Greeting("Android")
    }
}