package dev.drivebridge.wireless

import android.content.Context
import android.net.wifi.WifiManager
import dev.drivebridge.diagnostics.DiagnosticLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class NearbyCarScanner(context: Context, private val logger: DiagnosticLogger) {
    private val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager

    data class ScanResult(val cars: List<RememberedCar>, val message: String)

    suspend fun scan(): ScanResult = withContext(Dispatchers.IO) {
        if (!wifi.isWifiEnabled) return@withContext ScanResult(emptyList(), "Wi-Fi is turned off")
        // No Carbit UDP/mDNS service identifier is known from the supplied reverse-engineering
        // notes. Avoid scanning random LAN ports or presenting unrelated devices as car screens.
        logger.warn("Wireless", "Discovery is waiting for a verified vendor discovery protocol")
        ScanResult(emptyList(), "Vendor discovery protocol is not configured")
    }
}
