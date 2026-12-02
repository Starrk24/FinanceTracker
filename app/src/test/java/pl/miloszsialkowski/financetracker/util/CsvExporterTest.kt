package pl.miloszsialkowski.financetracker.util

import org.junit.Assert.assertTrue
import org.junit.Test
import pl.miloszsialkowski.financetracker.domain.FinanceTransaction
import pl.miloszsialkowski.financetracker.domain.TransactionType
import java.time.LocalDate

class CsvExporterTest {

    private val names = mapOf("c1" to "Jedzenie")

    private fun transaction(note: String) = FinanceTransaction(
        id = "t1",
        amountCents = 1250,
        type = TransactionType.EXPENSE,
        dateEpochDay = LocalDate.of(2026, 10, 5).toEpochDay(),
        note = note,
        categoryId = "c1"
    )

    @Test
    fun startsWithBomAndHeader() {
        val csv = CsvExporter.build(emptyList(), names)
        assertTrue(csv.startsWith("\uFEFFData;Typ;Kategoria;Kwota;Opis"))
    }

    @Test
    fun formatsRowWithPolishDateAndAmount() {
        val csv = CsvExporter.build(listOf(transaction("obiad")), names)
        assertTrue(csv.contains("05.10.2026;Wydatek;Jedzenie;12,50;obiad"))
    }

    @Test
    fun quotesFieldsWithSemicolons() {
        val csv = CsvExporter.build(listOf(transaction("kawa; ciastko")), names)
        assertTrue(csv.contains("\"kawa; ciastko\""))
    }

    @Test
    fun neutralizesFormulas() {
        val csv = CsvExporter.build(listOf(transaction("=1+1")), names)
        assertTrue(csv.contains(";'=1+1"))
    }
}