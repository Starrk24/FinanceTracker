package pl.miloszsialkowski.financetracker.util

import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

/** "12,50" albo "12.5" -> 1250 groszy. Zwraca null, gdy tekst jest niepoprawny. */
private val AMOUNT_REGEX = Regex("^\\d{1,9}([.,]\\d{1,2})?$")

/** "12,50" albo "12.5" -> 1250 groszy. Zwraca null, gdy tekst jest niepoprawny. */
fun parseToCents(input: String): Long? {
    val text = input.trim()
    if (!AMOUNT_REGEX.matches(text)) return null
    val value = text.replace(',', '.').toBigDecimal()
    if (value.signum() <= 0) return null
    return value.movePointRight(2).longValueExact()
}

/** 1250 -> "12,50 zł" (lub kwota w walucie `currencyCode`) */
fun formatCents(cents: Long, currencyCode: String = "PLN"): String {
    val formatter = NumberFormat.getCurrencyInstance(Locale("pl", "PL"))
    try {
        formatter.currency = java.util.Currency.getInstance(currencyCode)
    } catch (_: Exception) {}
    return formatter.format(BigDecimal.valueOf(cents, 2))
}
/** 1250 -> "12.50" (do wstawienia w pole edycji) */
fun centsToInput(cents: Long): String = BigDecimal.valueOf(cents, 2).toPlainString()