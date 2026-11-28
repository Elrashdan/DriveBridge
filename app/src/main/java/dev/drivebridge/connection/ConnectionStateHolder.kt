package dev.drivebridge.connection

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow


// UI state only. A CONNECTED state is published only after a transport and protocol
// handshake have both completed successfully.
enum class ConnectionPhase {
    IDLE, SEARCHING, FOUND_NEARBY, CONNECTING, NEEDS_TAP, CONNECTED, FAILED, NOT_FOUND, WIFI_OFF
}

enum class WirelessPhase { IDLE, SCANNING, FOUND, FAILED }

data class ConnectionSnapshot(
    val phase: ConnectionPhase = ConnectionPhase.IDLE,
    val wirelessPhase: WirelessPhase = WirelessPhase.IDLE,
    val carName: String? = null,
    val message: String? = null,
    val lastChangedAt: Long = System.currentTimeMillis()
)

class ConnectionStateHolder {
    private val mutable = MutableStateFlow(ConnectionSnapshot())
    val state: StateFlow<ConnectionSnapshot> = mutable.asStateFlow()

    fun update(phase: ConnectionPhase, message: String? = null, carName: String? = null) {
        mutable.value = mutable.value.copy(
            phase = phase,
            message = message,
            carName = carName ?: mutable.value.carName,
            lastChangedAt = System.currentTimeMillis()
        )
    }

    fun updateWireless(phase: WirelessPhase) {
        mutable.value = mutable.value.copy(wirelessPhase = phase, lastChangedAt = System.currentTimeMillis())
    }

    fun reset() { mutable.value = ConnectionSnapshot() }
}
