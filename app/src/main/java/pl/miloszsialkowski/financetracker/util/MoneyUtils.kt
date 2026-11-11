package pl.miloszsialkowski.financetracker.util

import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

/** "12,50" albo "12.5" -> 1250 groszy. Zwraca null, gdy tekst jest niepoprawny. */
fun parseToCents(input: String): Long? {
    val value = input.trim().replace(',', '.').toBigDecimalOrNull() ?: return null
    if (value <= BigDecimal.ZERO || value.scale() > 2) return null
    return value.movePointRight(2).longValueExact()
}

/** 1250 -> "12,50 zł" */
fun formatCents(cents: Long): String =
    NumberFormat.getCurrencyInstance(Locale("pl", "PL")).format(BigDecimal.valueOf(cents, 2))
/** 1250 -> "12.50" (do wstawienia w pole edycji) */
fun centsToInput(cents: Long): String = BigDecimal.valueOf(cents, 2).toPlainString()