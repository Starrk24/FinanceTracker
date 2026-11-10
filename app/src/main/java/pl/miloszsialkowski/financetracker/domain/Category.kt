package pl.miloszsialkowski.financetracker.domain

import com.google.firebase.firestore.DocumentId

data class Category(
    @DocumentId val id: String = "",
    val name: String = "",
    val colorHex: String = "#4CAF50"
)