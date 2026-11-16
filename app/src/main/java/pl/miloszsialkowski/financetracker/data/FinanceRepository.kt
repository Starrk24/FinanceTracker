package pl.miloszsialkowski.financetracker.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.WriteBatch
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import pl.miloszsialkowski.financetracker.domain.BackupData
import pl.miloszsialkowski.financetracker.domain.Budget
import pl.miloszsialkowski.financetracker.domain.Category
import pl.miloszsialkowski.financetracker.domain.FinanceTransaction

class FinanceRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    private fun userDoc() = db.collection("users").document(
        auth.currentUser?.uid ?: error("Brak zalogowanego użytkownika")
    )

    private fun categoriesRef() = userDoc().collection("categories")
    private fun transactionsRef() = userDoc().collection("transactions")

    private fun budgetsRef() = userDoc().collection("budgets")

    // ---------- Kategorie ----------

    fun observeCategories(): Flow<List<Category>> =
        observe(categoriesRef().orderBy("name"), Category::class.java)

    suspend fun addCategory(category: Category) {
        categoriesRef().add(category).await()
    }

    suspend fun updateCategory(category: Category) {
        categoriesRef().document(category.id).set(category).await()
    }

    suspend fun deleteCategory(categoryId: String) {
        val hasTransactions = !transactionsRef()
            .whereEqualTo("categoryId", categoryId)
            .limit(1)
            .get()
            .await()
            .isEmpty

        if (hasTransactions) {
            throw IllegalStateException("Kategoria ma transakcje")
        }

        categoriesRef().document(categoryId).delete()
        budgetsRef().document(categoryId).delete()
    }

    suspend fun ensureDefaultCategories() {
        if (!categoriesRef().limit(1).get().await().isEmpty) return
        listOf(
            "Jedzenie" to "#FF7043", "Transport" to "#42A5F5", "Rachunki" to "#AB47BC",
            "Rozrywka" to "#FFCA28", "Zdrowie" to "#EF5350", "Pensja" to "#66BB6A", "Inne" to "#78909C"
        ).forEach { (name, color) ->
            categoriesRef().add(Category(name = name, colorHex = color)) // bez await, patrz niżej
        }
    }

    // ---------- Transakcje ----------

    fun observeTransactions(): Flow<List<FinanceTransaction>> =
        observe(
            transactionsRef().orderBy("dateEpochDay", Query.Direction.DESCENDING),
            FinanceTransaction::class.java
        )

    suspend fun addTransaction(transaction: FinanceTransaction) {
        transactionsRef().add(transaction).await()
    }

    suspend fun updateTransaction(transaction: FinanceTransaction) {
        transactionsRef().document(transaction.id).set(transaction).await()
    }

    suspend fun deleteTransaction(transactionId: String) {
        transactionsRef().document(transactionId).delete().await()
    }

    fun observeBudgets(): Flow<List<Budget>> = observe(budgetsRef(), Budget::class.java)

    fun setBudget(budget: Budget) {
        budgetsRef().document(budget.categoryId).set(budget)
    }

    fun deleteBudget(categoryId: String) {
        budgetsRef().document(categoryId).delete()
    }


    private fun <T : Any> observe(query: Query, clazz: Class<T>): Flow<List<T>> = callbackFlow {
        val registration = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                android.util.Log.e("FinanceRepo", "Błąd nasłuchiwania", error)
                return@addSnapshotListener
            }
            trySend(snapshot?.toObjects(clazz) ?: emptyList())
        }
        awaitClose { registration.remove() }
    }

    suspend fun loadBackupData(): BackupData = BackupData(
        categories = categoriesRef().get().await().toObjects(Category::class.java),
        transactions = transactionsRef().get().await().toObjects(FinanceTransaction::class.java),
        budgets = budgetsRef().get().await().toObjects(Budget::class.java)
    )

    suspend fun restoreBackup(data: BackupData) {
        val operations = buildList<(WriteBatch) -> Unit> {
            data.categories.forEach { c -> add { it.set(categoriesRef().document(c.id), c) } }
            data.transactions.forEach { t -> add { it.set(transactionsRef().document(t.id), t) } }
            data.budgets.forEach { b -> add { it.set(budgetsRef().document(b.categoryId), b) } }
        }
        operations.chunked(400).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { operation -> operation(batch) }
            batch.commit().await()
        }
    }
}