package dev.drivebridge.link

import dev.drivebridge.diagnostics.ProtocolSniffer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class CarSession(
    private val transport: CarTransport,
    private val scope: CoroutineScope,
    private val sniffer: ProtocolSniffer,
    private val onTouch: (CarProtocol.TouchEvent) -> Unit,
    private val onCarInfo: (CarProtocol.CarInfo) -> Unit,
    private val onError: (Throwable) -> Unit
) {
    private var readJob: Job? = null

    suspend fun start() {
        transport.open()
        readJob = scope.launch {
            val decoder = CarProtocol.StreamDecoder()
            try {
                while (transport.isAlive) {
                    val bytes = transport.read() ?: break
                    sniffer.capture("RX", bytes)
                    decoder.feed(bytes).forEach { frame ->
                        runCatching {
                            when (frame.type) {
                                CarProtocol.TOUCH -> onTouch(CarProtocol.decodeTouch(frame.payload))
                                CarProtocol.CAR_INFO -> onCarInfo(CarProtocol.decodeCarInfo(frame.payload))
                            }
                        }.onFailure(onError)
                    }
                }
            } catch (t: Throwable) { onError(t) }
        }
    }

    suspend fun sendVideo(bytes: ByteArray) {
        val packet = CarProtocol.encode(CarProtocol.VIDEO_FRAME, bytes)
        sniffer.capture("TX", packet)
        transport.write(packet)
    }

    suspend fun sendTouch(event: CarProtocol.TouchEvent) {
        transport.write(CarProtocol.encode(CarProtocol.TOUCH, CarProtocol.encodeTouch(event)))
    }

    suspend fun heartbeat() { transport.write(CarProtocol.encode(CarProtocol.HEARTBEAT, ByteArray(0))) }

    fun close() {
        readJob?.cancel()
        readJob = null
        transport.close()
    }
}
