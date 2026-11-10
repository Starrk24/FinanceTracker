package pl.miloszsialkowski.financetracker.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import pl.miloszsialkowski.financetracker.data.FinanceRepository
import pl.miloszsialkowski.financetracker.domain.Category
import pl.miloszsialkowski.financetracker.domain.FinanceTransaction
import pl.miloszsialkowski.financetracker.domain.TransactionType

data class HomeUiState(
    val transactions: List<FinanceTransaction> = emptyList(),
    val categories: List<Category> = emptyList(),
    val incomeCents: Long = 0,
    val expenseCents: Long = 0
) {
    val balanceCents: Long get() = incomeCents - expenseCents
}

class FinanceViewModel(
    private val repository: FinanceRepository = FinanceRepository()
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = combine(
        repository.observeTransactions(),
        repository.observeCategories()
    ) { transactions, categories ->
        HomeUiState(
            transactions = transactions,
            categories = categories,
            incomeCents = transactions.filter { it.type == TransactionType.INCOME }.sumOf { it.amountCents },
            expenseCents = transactions.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountCents }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    init {
        viewModelScope.launch { repository.ensureDefaultCategories() }
    }

    fun addTransaction(amountCents: Long, type: TransactionType, categoryId: String, note: String) {
        viewModelScope.launch {
            repository.addTransaction(
                FinanceTransaction(amountCents = amountCents, type = type, categoryId = categoryId, note = note)
            )
        }
    }

    fun deleteTransaction(id: String) {
        viewModelScope.launch { repository.deleteTransaction(id) }
    }
}