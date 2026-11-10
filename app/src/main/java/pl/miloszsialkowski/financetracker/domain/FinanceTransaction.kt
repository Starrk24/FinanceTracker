package pl.miloszsialkowski.financetracker.domain

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.Exclude
import java.time.LocalDate

enum class TransactionType { INCOME, EXPENSE }

data class FinanceTransaction(
    @DocumentId val id: String = "",
    val amountCents: Long = 0,
    val type: TransactionType = TransactionType.EXPENSE,
    val dateEpochDay: Long = LocalDate.now().toEpochDay(),
    val note: String = "",
    val categoryId: String = ""
) {
    @get:Exclude
    val date: LocalDate
        get() = LocalDate.ofEpochDay(dateEpochDay)
}