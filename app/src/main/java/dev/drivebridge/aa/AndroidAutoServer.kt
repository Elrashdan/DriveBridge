package dev.drivebridge.aa

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch

class AaReconnectBus {
    private val events = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val flow = events.asSharedFlow()
    fun requestReconnect() { events.tryEmit(Unit) }
}

interface AaProtocolDriver {
    suspend fun connect(host: String, port: Int, identity: HeadUnitIdentity, capabilities: AaServiceCapabilities)
    suspend fun disconnect()
}

class ProtocolNotConfiguredException : IllegalStateException(
    "Android Auto wire protocol driver is not implemented. A verified head-unit protocol and user-supplied identity are required."
)

/** Placeholder boundary. It never claims a session is connected without a real protocol driver. */
class UnconfiguredAaProtocolDriver : AaProtocolDriver {
    override suspend fun connect(host: String, port: Int, identity: HeadUnitIdentity, capabilities: AaServiceCapabilities) {
        throw ProtocolNotConfiguredException()
    }
    override suspend fun disconnect() = Unit
}

class AndroidAutoServer(
    private val identity: AaIdentity,
    private val discovery: AaServiceDiscovery,
    private val driver: AaProtocolDriver = UnconfiguredAaProtocolDriver()
) {
    @Volatile private var running = false

    suspend fun start(host: String, port: Int) {
        check(!running) { "Android Auto session already running" }
        val credentials = identity.load()
        driver.connect(host, port, credentials, discovery.capabilities)
        running = true
    }

    suspend fun stop() {
        running = false
        driver.disconnect()
    }

    fun isRunning(): Boolean = running
}
