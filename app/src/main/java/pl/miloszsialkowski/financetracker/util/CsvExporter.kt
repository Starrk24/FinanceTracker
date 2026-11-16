package pl.miloszsialkowski.financetracker.util

import android.content.Context
import android.net.Uri
import pl.miloszsialkowski.financetracker.domain.FinanceTransaction
import pl.miloszsialkowski.financetracker.domain.TransactionType
import java.io.IOException
import java.math.BigDecimal

object CsvExporter {

    private const val SEPARATOR = ";"
    private const val NEW_LINE = "\r\n"
    private const val BOM = "\uFEFF"

    fun build(
        transactions: List<FinanceTransaction>,
        categoryNames: Map<String, String>
    ): String {
        val sb = StringBuilder(BOM)
        sb.append("Data;Typ;Kategoria;Kwota;Opis").append(NEW_LINE)

        transactions.sortedBy { it.dateEpochDay }.forEach { t ->
            val columns = listOf(
                formatDate(t.date),
                if (t.type == TransactionType.INCOME) "Przychód" else "Wydatek",
                escape(categoryNames[t.categoryId] ?: "Bez kategorii"),
                BigDecimal.valueOf(t.amountCents, 2).toPlainString().replace('.', ','),
                escape(t.note)
            )
            sb.append(columns.joinToString(SEPARATOR)).append(NEW_LINE)
        }
        return sb.toString()
    }

    /** Zapisuje tekst pod wskazanym adresem. Zwraca true, gdy się udało. */
    fun writeTo(context: Context, uri: Uri, content: String): Boolean = try {
        context.contentResolver.openOutputStream(uri)?.use { stream ->
            stream.write(content.toByteArray(Charsets.UTF_8))
        } != null
    } catch (e: IOException) {
        false
    }

    private fun escape(value: String): String {
        val safe = if (value.isNotEmpty() && value.first() in "=+-@") "'$value" else value
        val needsQuotes = safe.any { it == ';' || it == '"' || it == '\n' || it == '\r' }
        return if (needsQuotes) "\"" + safe.replace("\"", "\"\"") + "\"" else safe
    }
}