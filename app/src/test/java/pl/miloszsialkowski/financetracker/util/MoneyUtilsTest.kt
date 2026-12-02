package pl.miloszsialkowski.financetracker.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MoneyUtilsTest {

    @Test
    fun parsesCommaAndDot() {
        assertEquals(1250L, parseToCents("12,50"))
        assertEquals(1250L, parseToCents("12.5"))
        assertEquals(100L, parseToCents("  1 "))
    }

    @Test
    fun rejectsInvalidInput() {
        listOf("", "abc", "0", "0,00", "-5", "12,345", "1e3", "12.").forEach { input ->
            assertNull("Powinno odrzucić: \"$input\"", parseToCents(input))
        }
    }

    @Test
    fun rejectsTooLargeAmount() {
        assertNull(parseToCents("99999999999999999999"))
    }

    @Test
    fun formatsCentsWithDifferentCurrencies() {
        val plnResult = formatCents(1250L, "PLN")
        org.junit.Assert.assertTrue("Wynik $plnResult powinien zawierać PLN lub zł", plnResult.contains("PLN") || plnResult.contains("zł"))

        val eurResult = formatCents(1250L, "EUR")
        org.junit.Assert.assertTrue("Wynik $eurResult powinien zawierać EUR lub €", eurResult.contains("EUR") || eurResult.contains("€"))
    }
}