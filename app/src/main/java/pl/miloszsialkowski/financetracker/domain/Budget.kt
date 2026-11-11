package pl.miloszsialkowski.financetracker.domain

data class Budget(
    val categoryId: String = "",
    val limitCents: Long = 0
)