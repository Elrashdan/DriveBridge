package dev.drivebridge.link

/** ADB-style USB requires a companion adb daemon/permission flow and is not implemented here. */
class AdbStyleTransport : CarTransport {
    override val isAlive: Boolean = false
    override suspend fun open() { throw TransportUnavailableException("ADB-style transport is an adapter stub. Implement and authorize an ADB channel first.") }
    override suspend fun read(maxBytes: Int): ByteArray? = null
    override suspend fun write(data: ByteArray) { throw TransportUnavailableException("ADB-style transport is not open") }
    override fun close() = Unit
}
