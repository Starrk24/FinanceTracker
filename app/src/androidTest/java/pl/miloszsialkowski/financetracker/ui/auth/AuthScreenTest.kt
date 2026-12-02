package pl.miloszsialkowski.financetracker.ui.auth

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class AuthScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun loginModeInputsAndSubmitTriggerCallbacks() {
        var loginClicked = false
        var lastEmail = ""
        var lastPassword = ""

        composeTestRule.setContent {
            var state by remember { mutableStateOf(AuthUiState()) }

            AuthContent(
                state = state,
                onEmailChange = {
                    state = state.copy(email = it)
                    lastEmail = it
                },
                onPasswordChange = {
                    state = state.copy(password = it)
                    lastPassword = it
                },
                onLogin = { loginClicked = true },
                onRegister = {}
            )
        }

        composeTestRule.onNodeWithText("Zaloguj się").assertIsDisplayed()

        composeTestRule.onNodeWithText("E-mail").performTextInput("user@test.pl")
        composeTestRule.onNodeWithText("Hasło").performTextInput("tajne123")
        composeTestRule.onNodeWithText("Zaloguj").performClick()

        composeTestRule.waitForIdle()

        assertEquals("user@test.pl", lastEmail)
        assertEquals("tajne123", lastPassword)
        assertTrue(loginClicked)
    }

    @Test
    fun switchingToRegisterModeUpdatesUiAndTriggersRegister() {
        var registerClicked = false

        composeTestRule.setContent {
            AuthContent(
                state = AuthUiState(),
                onEmailChange = {},
                onPasswordChange = {},
                onLogin = {},
                onRegister = { registerClicked = true }
            )
        }

        // Przełączenie na rejestrację
        composeTestRule.onNodeWithText("Nie masz konta? Zarejestruj się").performClick()

        composeTestRule.onNodeWithText("Utwórz konto").assertIsDisplayed()
        composeTestRule.onNodeWithText("Masz już konto? Zaloguj się").assertIsDisplayed()

        composeTestRule.onNodeWithText("Zarejestruj").performClick()
        assertTrue(registerClicked)
    }

    @Test
    fun togglePasswordVisibilitySwitchesButtonLabel() {
        composeTestRule.setContent {
            AuthContent(
                state = AuthUiState(password = "haslo123"),
                onEmailChange = {},
                onPasswordChange = {},
                onLogin = {},
                onRegister = {}
            )
        }

        composeTestRule.onNodeWithText("Pokaż").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithText("Ukryj").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithText("Pokaż").assertIsDisplayed()
    }

    @Test
    fun displaysErrorMessageWhenStateHasError() {
        val errorMessage = "Nieprawidłowy e-mail lub hasło"

        composeTestRule.setContent {
            AuthContent(
                state = AuthUiState(error = errorMessage),
                onEmailChange = {},
                onPasswordChange = {},
                onLogin = {},
                onRegister = {}
            )
        }

        composeTestRule.onNodeWithText(errorMessage).assertIsDisplayed()
    }

    @Test
    fun disablesSubmitButtonAndHidesTextWhenLoading() {
        composeTestRule.setContent {
            AuthContent(
                state = AuthUiState(isLoading = true),
                onEmailChange = {},
                onPasswordChange = {},
                onLogin = {},
                onRegister = {}
            )
        }

        composeTestRule.onNodeWithTag("auth_submit_button").assertIsNotEnabled()
        composeTestRule.onNodeWithText("Zaloguj").assertDoesNotExist()
    }
}