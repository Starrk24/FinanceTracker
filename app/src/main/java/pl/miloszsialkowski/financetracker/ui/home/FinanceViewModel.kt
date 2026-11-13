package pl.miloszsialkowski.financetracker.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pl.miloszsialkowski.financetracker.data.FinanceRepository
import pl.miloszsialkowski.financetracker.domain.Category
import pl.miloszsialkowski.financetracker.domain.FinanceTransaction
import pl.miloszsialkowski.financetracker.domain.TransactionType
import java.time.YearMonth
import kotlinx.coroutines.flow.*
import pl.miloszsialkowski.financetracker.domain.Budget

data class TransactionFilter(
    val query: String = "",
    val type: TransactionType? = null,
    val categoryId: String? = null,
    val fromEpochDay: Long? = null,
    val toEpochDay: Long? = null
) {
    val isActive: Boolean
        get() = query.isNotBlank() || type != null || categoryId != null ||
                fromEpochDay != null || toEpochDay != null
}
data class HomeUiState(
    val transactions: List<FinanceTransaction> = emptyList(),
    val categories: List<Category> = emptyList(),
    val incomeCents: Long = 0,
    val expenseCents: Long = 0,
    val filter: TransactionFilter = TransactionFilter(),
    val totalCount: Int = 0
) {
    val balanceCents: Long get() = incomeCents - expenseCents
}

data class CategorySlice(val name: String, val colorHex: String, val amountCents: Long)

data class MonthTotal(val month: YearMonth, val incomeCents: Long, val expenseCents: Long)

data class ReportUiState(
    val month: YearMonth = YearMonth.now(),
    val incomeCents: Long = 0,
    val expenseCents: Long = 0,
    val slices: List<CategorySlice> = emptyList(),
    val trend: List<MonthTotal> = emptyList()
) {
    val balanceCents: Long get() = incomeCents - expenseCents
}

data class BudgetItem(
    val category: Category,
    val limitCents: Long?,     // null = brak ustawionego limitu
    val spentCents: Long
) {
    val progress: Float
        get() = if (limitCents == null || limitCents == 0L) 0f else spentCents.toFloat() / limitCents
    val isExceeded: Boolean
        get() = limitCents != null && spentCents > limitCents
}

data class BudgetUiState(
    val month: YearMonth = YearMonth.now(),
    val items: List<BudgetItem> = emptyList()
)

class FinanceViewModel(
    private val repository: FinanceRepository = FinanceRepository()
) : ViewModel() {

    private val filter = MutableStateFlow(TransactionFilter())

    val uiState: StateFlow<HomeUiState> = combine(
        repository.observeTransactions(),
        repository.observeCategories(),
        filter
    ) { all, categories, f ->
        val names = categories.associate { it.id to it.name }
        val q = f.query.trim()

        val filtered = all.filter { t ->
            (f.type == null || t.type == f.type) &&
                    (f.categoryId == null || t.categoryId == f.categoryId) &&
                    (f.fromEpochDay == null || t.dateEpochDay >= f.fromEpochDay) &&
                    (f.toEpochDay == null || t.dateEpochDay <= f.toEpochDay) &&
                    (q.isEmpty() ||
                            t.note.contains(q, ignoreCase = true) ||
                            (names[t.categoryId] ?: "").contains(q, ignoreCase = true))
        }

        HomeUiState(
            transactions = filtered,
            categories = categories,
            incomeCents = filtered.filter { it.type == TransactionType.INCOME }.sumOf { it.amountCents },
            expenseCents = filtered.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountCents },
            filter = f,
            totalCount = all.size
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())
    private val selectedMonth = MutableStateFlow(YearMonth.now())

    val reportState: StateFlow<ReportUiState> = combine(
        repository.observeTransactions(),
        repository.observeCategories(),
        selectedMonth
    ) { transactions, categories, month ->

        fun inMonth(t: FinanceTransaction, m: YearMonth) =
            t.dateEpochDay in m.atDay(1).toEpochDay()..m.atEndOfMonth().toEpochDay()

        val monthTransactions = transactions.filter { inMonth(it, month) }
        val byId = categories.associateBy { it.id }

        val slices = monthTransactions
            .filter { it.type == TransactionType.EXPENSE }
            .groupBy { it.categoryId }
            .map { (categoryId, list) ->
                CategorySlice(
                    name = byId[categoryId]?.name ?: "Bez kategorii",
                    colorHex = byId[categoryId]?.colorHex ?: "#9E9E9E",
                    amountCents = list.sumOf { it.amountCents }
                )
            }
            .sortedByDescending { it.amountCents }

        val trend = (5 downTo 0).map { back ->
            val m = month.minusMonths(back.toLong())
            val inThatMonth = transactions.filter { inMonth(it, m) }
            MonthTotal(
                month = m,
                incomeCents = inThatMonth.filter { it.type == TransactionType.INCOME }.sumOf { it.amountCents },
                expenseCents = inThatMonth.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountCents }
            )
        }

        ReportUiState(
            month = month,
            incomeCents = monthTransactions.filter { it.type == TransactionType.INCOME }.sumOf { it.amountCents },
            expenseCents = monthTransactions.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountCents },
            slices = slices,
            trend = trend
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReportUiState())
    val budgetState: StateFlow<BudgetUiState> = combine(
        repository.observeTransactions(),
        repository.observeCategories(),
        repository.observeBudgets(),
        selectedMonth
    ) { transactions, categories, budgets, month ->
        val from = month.atDay(1).toEpochDay()
        val to = month.atEndOfMonth().toEpochDay()

        val spentByCategory = transactions
            .filter { it.type == TransactionType.EXPENSE && it.dateEpochDay in from..to }
            .groupBy { it.categoryId }
            .mapValues { (_, list) -> list.sumOf { it.amountCents } }

        val limits = budgets.associate { it.categoryId to it.limitCents }

        BudgetUiState(
            month = month,
            items = categories.map { c ->
                BudgetItem(c, limits[c.id], spentByCategory[c.id] ?: 0L)
            }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BudgetUiState())


    fun previousMonth() = selectedMonth.update { it.minusMonths(1) }
    fun nextMonth() = selectedMonth.update { it.plusMonths(1) }

    fun setBudget(categoryId: String, limitCents: Long) =
        repository.setBudget(Budget(categoryId, limitCents))

    fun removeBudget(categoryId: String) = repository.deleteBudget(categoryId)
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        viewModelScope.launch { repository.ensureDefaultCategories() }
    }

    fun saveTransaction(transaction: FinanceTransaction) {
        viewModelScope.launch {
            if (transaction.id.isBlank()) repository.addTransaction(transaction)
            else repository.updateTransaction(transaction)
        }
    }

    fun deleteTransaction(id: String) {
        viewModelScope.launch { repository.deleteTransaction(id) }
    }

    fun saveCategory(category: Category) {
        viewModelScope.launch {
            if (category.id.isBlank()) repository.addCategory(category)
            else repository.updateCategory(category)
        }
    }

    fun deleteCategory(categoryId: String) {
        viewModelScope.launch {
            try {
                repository.deleteCategory(categoryId)
            } catch (e: IllegalStateException) {
                _messages.emit("Nie można usunąć kategorii, która ma transakcje")
            }
        }
    }
    fun setQuery(query: String) = filter.update { it.copy(query = query) }
    fun setTypeFilter(type: TransactionType?) = filter.update { it.copy(type = type) }
    fun setCategoryFilter(categoryId: String?) = filter.update { it.copy(categoryId = categoryId) }
    fun setDateRange(from: Long?, to: Long?) =
        filter.update { it.copy(fromEpochDay = from, toEpochDay = to) }
    fun clearFilters() { filter.value = TransactionFilter() }
}