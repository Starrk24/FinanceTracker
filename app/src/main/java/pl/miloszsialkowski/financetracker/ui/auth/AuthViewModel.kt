package pl.miloszsialkowski.financetracker.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseUser
import pl.miloszsialkowski.financetracker.data.AuthRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class AuthUiState(
    val email: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val error: String? = null
)

class AuthViewModel(
    private val repository: AuthRepository = AuthRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    val user: StateFlow<FirebaseUser?> = repository.authState.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = repository.currentUser
    )

    fun onEmailChange(value: String) =
        _uiState.update { it.copy(email = value, error = null) }

    fun onPasswordChange(value: String) =
        _uiState.update { it.copy(password = value, error = null) }

    fun login() = submit { email, password -> repository.login(email, password) }

    fun register() = submit { email, password -> repository.register(email, password) }

    fun logout() = repository.logout()

    private fun submit(action: suspend (String, String) -> Result<Unit>) {
        val state = _uiState.value
        val validationError = validate(state.email, state.password)
        if (validationError != null) {
            _uiState.update { it.copy(error = validationError) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val result = action(state.email.trim(), state.password)
            result.exceptionOrNull()?.let { android.util.Log.e("AuthVM", "Błąd Firebase Auth", it) }
            _uiState.update {
                it.copy(
                    isLoading = false,
                    error = result.exceptionOrNull()?.let { e -> translateError(e) }
                )
            }
        }
    }

    private fun validate(email: String, password: String): String? {
        if (email.isBlank() || !android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) {
            return "Podaj poprawny adres e-mail"
        }
        if (password.length < 6) {
            return "Hasło musi mieć co najmniej 6 znaków"
        }
        return null
    }

    private fun translateError(e: Throwable): String = when (e) {
        is com.google.firebase.auth.FirebaseAuthInvalidCredentialsException ->
            "Nieprawidłowy e-mail lub hasło"
        is com.google.firebase.auth.FirebaseAuthUserCollisionException ->
            "Konto z takim e-mailem już istnieje"
        is com.google.firebase.FirebaseNetworkException ->
            "Brak połączenia z internetem"
        else -> "Wystąpił błąd. Spróbuj ponownie"
    }
}