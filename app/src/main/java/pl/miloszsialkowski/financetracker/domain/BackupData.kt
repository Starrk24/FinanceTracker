package pl.miloszsialkowski.financetracker.domain

data class BackupData(
    val categories: List<Category>,
    val transactions: List<FinanceTransaction>,
    val budgets: List<Budget>
)