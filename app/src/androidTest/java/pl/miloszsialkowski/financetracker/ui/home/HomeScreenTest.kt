package pl.miloszsialkowski.financetracker.ui.home

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class HomeScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun displaysEmailAndTriggersLogoutOnClick() {
        var logoutClicked = false

        composeTestRule.setContent {
            HomeScreen(
                email = "test@example.com",
                onLogout = { logoutClicked = true }
            )
        }

        composeTestRule.onNodeWithText("Zalogowano jako").assertIsDisplayed()
        composeTestRule.onNodeWithText("test@example.com").assertIsDisplayed()

        composeTestRule.onNodeWithText("Wyloguj").performClick()
        assertTrue(logoutClicked)
    }

    @Test
    fun displaysDashWhenEmailIsNull() {
        composeTestRule.setContent {
            HomeScreen(email = null, onLogout = {})
        }

        composeTestRule.onNodeWithText("-").assertIsDisplayed()
    }
}