package dev.drivebridge.wireless

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private val Context.carsDataStore by preferencesDataStore(name = "drivebridge_cars")

data class RememberedCar(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val address: String = "",
    val transport: String = "usb",
    val lastConnectedAt: Long = 0L
)

class RememberedCarStore(private val context: Context) {
    private val key = stringPreferencesKey("remembered_cars")
    val cars: Flow<List<RememberedCar>> = context.carsDataStore.data.map { p ->
        runCatching {
            val array = JSONArray(p[key].orEmpty())
            (0 until array.length()).mapNotNull { index -> array.optJSONObject(index)?.let { o ->
                RememberedCar(o.optString("id"), o.optString("name"), o.optString("address"), o.optString("transport"), o.optLong("lastConnectedAt"))
            } }
        }.getOrDefault(emptyList())
    }

    suspend fun save(car: RememberedCar) {
        context.carsDataStore.edit { p ->
            val existing = runCatching { JSONArray(p[key].orEmpty()) }.getOrElse { JSONArray() }
            val items = (0 until existing.length()).mapNotNull { existing.optJSONObject(it) }
                .filterNot { it.optString("id") == car.id }
            p[key] = JSONArray().apply {
                items.forEach { put(it) }
                put(JSONObject().apply {
                    put("id", car.id); put("name", car.name); put("address", car.address)
                    put("transport", car.transport); put("lastConnectedAt", car.lastConnectedAt)
                })
            }.toString()
        }
    }

    suspend fun delete(id: String) {
        context.carsDataStore.edit { p ->
            val existing = runCatching { JSONArray(p[key].orEmpty()) }.getOrElse { JSONArray() }
            p[key] = JSONArray().apply {
                for (i in 0 until existing.length()) {
                    val item = existing.optJSONObject(i) ?: continue
                    if (item.optString("id") != id) put(item)
                }
            }.toString()
        }
    }
}
