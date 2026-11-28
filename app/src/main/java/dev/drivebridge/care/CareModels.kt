package dev.drivebridge.care

data class MaintenanceRecord(
    val id: String,
    val date: String,
    val km: Int,
    val type: String,
    val cost: Double,
    val workshop: String = "",
    val notes: String = ""
)

data class FuelRecord(
    val id: String,
    val date: String,
    val km: Int,
    val liters: Double,
    val cost: Double
)

data class ExpenseRecord(
    val id: String,
    val date: String,
    val category: String,
    val amount: Double,
    val notes: String = ""
)

data class Workshop(
    val id: String,
    val name: String,
    val phone: String = "",
    val address: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null
)

data class EmergencyContact(val id: String, val name: String, val phone: String)
data class LiveCarState(val speedKmh: Int? = null, val odometer: Int? = null, val lamps: List<String> = emptyList())
data class NextMaintenanceInfo(val nextOilChangeKm: Int? = null, val nextMilestoneKm: Int? = null, val kmRemaining: Int? = null)

data class CareData(
    val maintenance: List<MaintenanceRecord> = emptyList(),
    val fuel: List<FuelRecord> = emptyList(),
    val expenses: List<ExpenseRecord> = emptyList(),
    val workshops: List<Workshop> = emptyList(),
    val emergencyContacts: List<EmergencyContact> = emptyList(),
    val carName: String = "",
    val plateNumber: String = "",
    val inspectionDueDate: String = ""
) {
    val averageKmPerLiter: Double?
        get() {
            val sorted = fuel.sortedBy { it.km }
            if (sorted.size < 2) return null
            val distance = sorted.last().km - sorted.first().km
            val liters = sorted.drop(1).sumOf { it.liters }
            return if (distance > 0 && liters > 0) distance / liters else null
        }
}
