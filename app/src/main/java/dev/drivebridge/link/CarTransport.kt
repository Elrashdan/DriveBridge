package dev.drivebridge.link

interface CarTransport : AutoCloseable {
    suspend fun open()
    suspend fun read(maxBytes: Int = 64 * 1024): ByteArray?
    suspend fun write(data: ByteArray)
    val isAlive: Boolean
    override fun close()
}

class TransportUnavailableException(message: String) : IllegalStateException(message)
