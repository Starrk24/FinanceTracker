package pl.miloszsialkowski.financetracker.util

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private val formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy")

fun formatDate(date: LocalDate): String = date.format(formatter)

fun formatMonth(month: YearMonth): String {
    val name = month.month.getDisplayName(
        java.time.format.TextStyle.FULL_STANDALONE, Locale("pl", "PL")
    )
    return "${name.replaceFirstChar { it.uppercase() }} ${month.year}"
}

fun millisToEpochDay(millis: Long): Long =
    Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay()

fun formatMonthShort(month: YearMonth): String =
    month.month.getDisplayName(java.time.format.TextStyle.SHORT, Locale("pl", "PL"))