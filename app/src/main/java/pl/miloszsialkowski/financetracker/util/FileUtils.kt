package pl.miloszsialkowski.financetracker.util

import android.content.Context
import android.net.Uri
import java.io.IOException

object FileUtils {
    private const val MAX_CHARS = 5_000_000

    /** Odczytuje plik tekstowy. Zwraca null przy błędzie albo gdy plik jest zbyt duży. */
    fun readText(context: Context, uri: Uri): String? = try {
        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { reader ->
            val builder = StringBuilder()
            val buffer = CharArray(8192)
            while (true) {
                val count = reader.read(buffer)
                if (count < 0) break
                builder.append(buffer, 0, count)
                if (builder.length > MAX_CHARS) return@use null
            }
            builder.toString()
        }
    } catch (e: IOException) {
        null
    }
}