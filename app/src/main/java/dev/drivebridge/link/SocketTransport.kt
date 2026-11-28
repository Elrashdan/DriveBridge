package dev.drivebridge.link

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.atomic.AtomicBoolean

class SocketTransport(private val host: String, private val port: Int, private val timeoutMs: Int = 5_000) : CarTransport {
    private var socket: Socket? = null
    private val alive = AtomicBoolean(false)
    override val isAlive: Boolean get() = alive.get() && socket?.isConnected == true && socket?.isClosed == false

    override suspend fun open() = withContext(Dispatchers.IO) {
        if (isAlive) return@withContext
        require(port in 1..65535) { "Invalid TCP port" }
        val candidate = Socket()
        try {
            candidate.connect(InetSocketAddress(host, port), timeoutMs)
            candidate.tcpNoDelay = true
            socket = candidate
            alive.set(true)
        } catch (t: Throwable) {
            runCatching { candidate.close() }
            throw t
        }
    }

    override suspend fun read(maxBytes: Int): ByteArray? = withContext(Dispatchers.IO) {
        val stream = socket?.getInputStream() ?: throw TransportUnavailableException("TCP transport is not open")
        val buffer = ByteArray(maxBytes.coerceIn(1, 1024 * 1024))
        val count = stream.read(buffer)
        if (count < 0) { alive.set(false); null } else buffer.copyOf(count)
    }

    override suspend fun write(data: ByteArray) = withContext(Dispatchers.IO) {
        val stream = socket?.getOutputStream() ?: throw TransportUnavailableException("TCP transport is not open")
        stream.write(data)
        stream.flush()
    }

    override fun close() {
        alive.set(false)
        runCatching { socket?.close() }
        socket = null
    }
}
