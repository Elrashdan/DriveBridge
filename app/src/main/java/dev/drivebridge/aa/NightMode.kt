package dev.drivebridge.aa

import java.time.LocalDate
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.sin

object NightMode {
    /** Approximate civil sunrise/sunset; used only for UI theme hints, not navigation or safety. */
    fun isNight(latitude: Double, longitude: Double, date: LocalDate = LocalDate.now()): Boolean {
        val day = date.dayOfYear
        val gamma = 2.0 * Math.PI / 365.0 * (day - 1)
        val decl = 0.006918 - 0.399912 * cos(gamma) + 0.070257 * sin(gamma) -
            0.006758 * cos(2 * gamma) + 0.000907 * sin(2 * gamma) -
            0.002697 * cos(3 * gamma) + 0.00148 * sin(3 * gamma)
        val lat = Math.toRadians(latitude.coerceIn(-89.0, 89.0))
        val cosHour = ((cos(Math.toRadians(90.833)) / (cos(lat) * cos(decl))) - kotlin.math.tan(lat) * kotlin.math.tan(decl)).coerceIn(-1.0, 1.0)
        val daylightHours = 2.0 * Math.toDegrees(acos(cosHour)) / 15.0
        val solarNoon = 12.0 - longitude / 15.0
        val sunrise = solarNoon - daylightHours / 2.0
        val sunset = solarNoon + daylightHours / 2.0
        val now = java.time.LocalTime.now().let { it.hour + it.minute / 60.0 }
        return now < sunrise || now > sunset
    }
}
