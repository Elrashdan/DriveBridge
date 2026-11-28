package dev.drivebridge.care

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.careDataStore by preferencesDataStore(name = "drivebridge_care")

class CareRepository(private val context: Context) {
    private val dataKey = stringPreferencesKey("care_json")
    val data: Flow<CareData> = context.careDataStore.data.map { p -> decode(p[dataKey].orEmpty()) }

    suspend fun addMaintenance(record: MaintenanceRecord) = mutate { it.copy(maintenance = it.maintenance + record) }
    suspend fun addFuel(record: FuelRecord) = mutate { it.copy(fuel = it.fuel + record) }
    suspend fun addExpense(record: ExpenseRecord) = mutate { it.copy(expenses = it.expenses + record) }
    suspend fun addWorkshop(workshop: Workshop) = mutate { it.copy(workshops = it.workshops + workshop) }
    suspend fun addEmergency(contact: EmergencyContact) = mutate { it.copy(emergencyContacts = it.emergencyContacts + contact) }

    suspend fun delete(id: String) = mutate { current ->
        current.copy(
            maintenance = current.maintenance.filterNot { it.id == id },
            fuel = current.fuel.filterNot { it.id == id },
            expenses = current.expenses.filterNot { it.id == id },
            workshops = current.workshops.filterNot { it.id == id },
            emergencyContacts = current.emergencyContacts.filterNot { it.id == id }
        )
    }

    suspend fun updateProfile(name: String, plate: String, inspection: String) = mutate {
        it.copy(carName = name, plateNumber = plate, inspectionDueDate = inspection)
    }

    private suspend fun mutate(transform: (CareData) -> CareData) {
        context.careDataStore.edit { prefs ->
            val current = decode(prefs[dataKey].orEmpty())
            prefs[dataKey] = encode(transform(current))
        }
    }

    private fun encode(data: CareData): String = JSONObject().apply {
        put("maintenance", JSONArray().apply { data.maintenance.forEach { r -> put(JSONObject().apply {
            put("id", r.id); put("date", r.date); put("km", r.km); put("type", r.type)
            put("cost", r.cost); put("workshop", r.workshop); put("notes", r.notes)
        }) } })
        put("fuel", JSONArray().apply { data.fuel.forEach { r -> put(JSONObject().apply {
            put("id", r.id); put("date", r.date); put("km", r.km); put("liters", r.liters); put("cost", r.cost)
        }) } })
        put("expenses", JSONArray().apply { data.expenses.forEach { r -> put(JSONObject().apply {
            put("id", r.id); put("date", r.date); put("category", r.category); put("amount", r.amount); put("notes", r.notes)
        }) } })
        put("workshops", JSONArray().apply { data.workshops.forEach { r -> put(JSONObject().apply {
            put("id", r.id); put("name", r.name); put("phone", r.phone); put("address", r.address)
            if (r.latitude != null) put("latitude", r.latitude)
            if (r.longitude != null) put("longitude", r.longitude)
        }) } })
        put("emergency", JSONArray().apply { data.emergencyContacts.forEach { r -> put(JSONObject().apply {
            put("id", r.id); put("name", r.name); put("phone", r.phone)
        }) } })
        put("carName", data.carName); put("plate", data.plateNumber); put("inspection", data.inspectionDueDate)
    }.toString()

    private fun decode(json: String): CareData = runCatching {
        if (json.isBlank()) return CareData()
        val root = JSONObject(json)
        val maintenance = root.optJSONArray("maintenance").toList { o -> MaintenanceRecord(
            id = o.optString("id"), date = o.optString("date"), km = o.optInt("km"),
            type = o.optString("type"), cost = o.optDouble("cost"), workshop = o.optString("workshop"), notes = o.optString("notes")
        ) }
        val fuel = root.optJSONArray("fuel").toList { o -> FuelRecord(
            id = o.optString("id"), date = o.optString("date"), km = o.optInt("km"),
            liters = o.optDouble("liters"), cost = o.optDouble("cost")
        ) }
        val expenses = root.optJSONArray("expenses").toList { o -> ExpenseRecord(
            id = o.optString("id"), date = o.optString("date"), category = o.optString("category"),
            amount = o.optDouble("amount"), notes = o.optString("notes")
        ) }
        val workshops = root.optJSONArray("workshops").toList { o -> Workshop(
            id = o.optString("id"), name = o.optString("name"), phone = o.optString("phone"),
            address = o.optString("address"), latitude = o.optDoubleOrNull("latitude"), longitude = o.optDoubleOrNull("longitude")
        ) }
        val emergency = root.optJSONArray("emergency").toList { o -> EmergencyContact(
            id = o.optString("id"), name = o.optString("name"), phone = o.optString("phone")
        ) }
        CareData(maintenance, fuel, expenses, workshops, emergency,
            root.optString("carName"), root.optString("plate"), root.optString("inspection"))
    }.getOrElse { CareData() }

    private fun <T> JSONArray?.toList(mapper: (JSONObject) -> T): List<T> {
        if (this == null) return emptyList()
        return (0 until length()).mapNotNull { index -> optJSONObject(index)?.let(mapper) }
    }

    private fun JSONObject.optDoubleOrNull(key: String): Double? = if (has(key) && !isNull(key)) optDouble(key) else null
}
