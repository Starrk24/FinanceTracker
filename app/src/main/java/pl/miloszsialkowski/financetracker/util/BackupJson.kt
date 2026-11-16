package pl.miloszsialkowski.financetracker.util

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import pl.miloszsialkowski.financetracker.domain.*

class BackupFormatException(message: String) : Exception(message)

object BackupJson {
    private const val VERSION = 1
    private const val MAX_ITEMS = 20_000
    private val COLOR_REGEX = Regex("^#[0-9A-Fa-f]{6}$")

    fun encode(data: BackupData): String {
        val root = JSONObject()
        root.put("app", "FinanceTracker")
        root.put("version", VERSION)

        root.put("categories", JSONArray().also { array ->
            data.categories.forEach {
                array.put(JSONObject().put("id", it.id).put("name", it.name).put("colorHex", it.colorHex))
            }
        })
        root.put("transactions", JSONArray().also { array ->
            data.transactions.forEach {
                array.put(
                    JSONObject()
                        .put("id", it.id)
                        .put("amountCents", it.amountCents)
                        .put("type", it.type.name)
                        .put("dateEpochDay", it.dateEpochDay)
                        .put("note", it.note)
                        .put("categoryId", it.categoryId)
                )
            }
        })
        root.put("budgets", JSONArray().also { array ->
            data.budgets.forEach {
                array.put(JSONObject().put("categoryId", it.categoryId).put("limitCents", it.limitCents))
            }
        })
        return root.toString(2)
    }

    fun decode(json: String): BackupData {
        try {
            val root = JSONObject(json)
            if (root.optInt("version", -1) != VERSION) {
                throw BackupFormatException("nieobsługiwana wersja pliku")
            }

            val categoriesJson = root.getJSONArray("categories")
            val transactionsJson = root.getJSONArray("transactions")
            val budgetsJson = root.getJSONArray("budgets")
            if (categoriesJson.length() + transactionsJson.length() + budgetsJson.length() > MAX_ITEMS) {
                throw BackupFormatException("plik zawiera zbyt wiele rekordów")
            }

            val categories = (0 until categoriesJson.length()).map { i ->
                val o = categoriesJson.getJSONObject(i)
                val id = o.getString("id")
                val name = o.getString("name")
                val color = o.getString("colorHex")
                check(isValidId(id), "niepoprawny identyfikator kategorii")
                check(name.isNotBlank(), "kategoria bez nazwy")
                check(COLOR_REGEX.matches(color), "niepoprawny kolor kategorii")
                Category(id = id, name = name, colorHex = color)
            }
            val categoryIds = categories.map { it.id }.toSet()

            val transactions = (0 until transactionsJson.length()).map { i ->
                val o = transactionsJson.getJSONObject(i)
                val id = o.getString("id")
                val amount = o.getLong("amountCents")
                val day = o.getLong("dateEpochDay")
                val categoryId = o.getString("categoryId")
                val type = TransactionType.valueOf(o.getString("type"))
                check(isValidId(id), "niepoprawny identyfikator transakcji")
                check(amount > 0, "niepoprawna kwota transakcji")
                check(day in 0..100_000, "niepoprawna data transakcji")
                check(categoryId in categoryIds, "transakcja odwołuje się do nieistniejącej kategorii")
                FinanceTransaction(
                    id = id, amountCents = amount, type = type,
                    dateEpochDay = day, note = o.optString("note", ""), categoryId = categoryId
                )
            }

            val budgets = (0 until budgetsJson.length()).map { i ->
                val o = budgetsJson.getJSONObject(i)
                val categoryId = o.getString("categoryId")
                val limit = o.getLong("limitCents")
                check(categoryId in categoryIds, "budżet odwołuje się do nieistniejącej kategorii")
                check(limit > 0, "niepoprawny limit budżetu")
                Budget(categoryId = categoryId, limitCents = limit)
            }

            return BackupData(categories, transactions, budgets)
        } catch (e: JSONException) {
            throw BackupFormatException("to nie jest poprawny plik kopii (brakujące lub błędne pola)")
        } catch (e: IllegalArgumentException) {
            throw BackupFormatException("nieznany typ transakcji")
        }
    }

    private fun isValidId(id: String) =
        id.isNotBlank() && id.length <= 100 && '/' !in id && !id.startsWith("__") && id != "." && id != ".."

    private fun check(condition: Boolean, message: String) {
        if (!condition) throw BackupFormatException(message)
    }
}