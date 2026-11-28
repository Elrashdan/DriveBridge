package dev.drivebridge.update

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class UpdateInfo(val version: String, val url: String, val notesArabic: String, val notesEnglish: String)

class UpdateChecker(private val jsonUrl: String) {
    suspend fun check(): UpdateInfo? = withContext(Dispatchers.IO) {
        require(jsonUrl.startsWith("https://")) { "Update endpoint must use HTTPS" }
        val connection = (URL(jsonUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8_000
            readTimeout = 8_000
            requestMethod = "GET"
            setRequestProperty("Accept", "application/json")
        }
        try {
            if (connection.responseCode !in 200..299) return@withContext null
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            UpdateInfo(
                version = json.optString("version"),
                url = json.optString("url"),
                notesArabic = json.optString("notes_ar"),
                notesEnglish = json.optString("notes_en")
            ).takeIf { it.version.isNotBlank() && it.url.startsWith("https://") }
        } finally {
            connection.disconnect()
        }
    }
}
