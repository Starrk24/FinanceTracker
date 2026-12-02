package pl.miloszsialkowski.financetracker.util

import org.junit.Assert.assertEquals
import org.junit.Test
import pl.miloszsialkowski.financetracker.domain.*

class BackupJsonTest {

    private val category = Category("c1", "Jedzenie", "#FF7043")
    private val transaction = FinanceTransaction("t1", 1250, TransactionType.EXPENSE, 20000, "obiad", "c1")
    private val budget = Budget("c1", 10000)
    private val data = BackupData(listOf(category), listOf(transaction), listOf(budget))

    @Test
    fun roundTripKeepsAllData() {
        assertEquals(data, BackupJson.decode(BackupJson.encode(data)))
    }

    @Test(expected = BackupFormatException::class)
    fun rejectsInvalidColor() {
        val bad = data.copy(categories = listOf(category.copy(colorHex = "red")))
        BackupJson.decode(BackupJson.encode(bad))
    }

    @Test(expected = BackupFormatException::class)
    fun rejectsTransactionWithUnknownCategory() {
        val bad = data.copy(transactions = listOf(transaction.copy(categoryId = "nie-ma")))
        BackupJson.decode(BackupJson.encode(bad))
    }

    @Test(expected = BackupFormatException::class)
    fun rejectsNonPositiveAmount() {
        val bad = data.copy(transactions = listOf(transaction.copy(amountCents = -5)))
        BackupJson.decode(BackupJson.encode(bad))
    }

    @Test(expected = BackupFormatException::class)
    fun rejectsGarbage() {
        BackupJson.decode("to nie jest json")
    }
}