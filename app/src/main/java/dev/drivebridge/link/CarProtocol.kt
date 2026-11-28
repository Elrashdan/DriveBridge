package dev.drivebridge.link

import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Documented DriveBridge reference envelope, not the proprietary Carbit/QD/PXC/MIRROR protocol. */
object CarProtocol {
    private val MAGIC = byteArrayOf(0x44, 0x42, 0x52, 0x47) // DBRG
    const val VIDEO_FRAME = 1
    const val TOUCH = 2
    const val CAR_INFO = 3
    const val HEARTBEAT = 4
    const val APP_STATUS = 5
    const val MAX_PAYLOAD = 8 * 1024 * 1024

    data class Frame(val type: Int, val payload: ByteArray)

    class StreamDecoder {
        private var buffer = ByteArray(0)

        @Synchronized
        fun feed(bytes: ByteArray): List<Frame> {
            require(buffer.size + bytes.size <= MAX_PAYLOAD * 2) { "Car stream buffer limit exceeded" }
            buffer += bytes
            val frames = mutableListOf<Frame>()
            while (buffer.size >= 9) {
                val magicAt = findMagic(buffer)
                if (magicAt < 0) {
                    buffer = buffer.takeLast(3).toByteArray()
                    break
                }
                if (magicAt > 0) buffer = buffer.copyOfRange(magicAt, buffer.size)
                if (buffer.size < 9) break
                val length = ByteBuffer.wrap(buffer, 5, 4).order(ByteOrder.BIG_ENDIAN).int
                require(length in 0..MAX_PAYLOAD) { "Invalid car frame length" }
                val frameLength = 9 + length
                if (buffer.size < frameLength) break
                frames += decode(buffer.copyOfRange(0, frameLength))
                buffer = buffer.copyOfRange(frameLength, buffer.size)
            }
            return frames
        }

        @Synchronized
        fun reset() { buffer = ByteArray(0) }

        private fun findMagic(bytes: ByteArray): Int {
            if (bytes.size < MAGIC.size) return -1
            for (i in 0..bytes.size - MAGIC.size) {
                if (MAGIC.indices.all { bytes[i + it] == MAGIC[it] }) return i
            }
            return -1
        }
    }
    data class TouchEvent(val action: Int, val x: Float, val y: Float)
    data class CarInfo(val screenWidth: Int?, val screenHeight: Int?, val features: Int, val speedKmh: Float?, val odometerKm: Int?, val lamps: Int)

    fun encode(type: Int, payload: ByteArray): ByteArray {
        require(type in 0..255 && payload.size <= MAX_PAYLOAD)
        return ByteBuffer.allocate(9 + payload.size).order(ByteOrder.BIG_ENDIAN)
            .put(MAGIC).put(type.toByte()).putInt(payload.size).put(payload).array()
    }

    fun decode(data: ByteArray): Frame {
        require(data.size >= 9) { "Truncated car frame" }
        require(MAGIC.indices.all { data[it] == MAGIC[it] }) { "Bad reference protocol magic" }
        val buffer = ByteBuffer.wrap(data).order(ByteOrder.BIG_ENDIAN)
        buffer.position(4)
        val type = buffer.get().toInt() and 0xFF
        val length = buffer.int
        require(length in 0..MAX_PAYLOAD && data.size == 9 + length) { "Invalid reference protocol frame length" }
        return Frame(type, ByteArray(length).also { buffer.get(it) })
    }

    fun encodeTouch(event: TouchEvent): ByteArray = ByteBuffer.allocate(9).order(ByteOrder.BIG_ENDIAN)
        .put(event.action.toByte()).putFloat(event.x).putFloat(event.y).array()

    fun decodeTouch(payload: ByteArray): TouchEvent {
        require(payload.size == 9)
        val b = ByteBuffer.wrap(payload).order(ByteOrder.BIG_ENDIAN)
        return TouchEvent(b.get().toInt() and 0xFF, b.float, b.float)
    }

    fun decodeCarInfo(payload: ByteArray): CarInfo {
        require(payload.size >= 16)
        val b = ByteBuffer.wrap(payload).order(ByteOrder.BIG_ENDIAN)
        val width = b.int
        val height = b.int
        val features = b.int
        val speed = b.float
        val odometer = if (b.remaining() >= 4) b.int else -1
        val lamps = if (b.remaining() >= 4) b.int else 0
        return CarInfo(width.takeIf { it > 0 }, height.takeIf { it > 0 }, features,
            speed.takeIf { it >= 0 }, odometer.takeIf { it >= 0 }, lamps)
    }
}
