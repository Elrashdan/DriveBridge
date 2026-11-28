package dev.drivebridge.aa

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Provisional frame envelope used by this project as an adapter boundary.
 * It is NOT asserted to be the official Android Auto framing format. Replace
 * it with a verified implementation before connecting to a production HU.
 */
data class AaFrame(val channelId: Int, val flags: Int, val payload: ByteArray)

class AaFraming(private val maxFrameBytes: Int = 8 * 1024 * 1024) {
    private val pending = ByteArrayOutputStream()

    fun encode(frame: AaFrame): ByteArray {
        require(frame.channelId in 0..0xFFFF)
        require(frame.flags in 0..0xFF)
        require(frame.payload.size <= maxFrameBytes)
        return ByteBuffer.allocate(7 + frame.payload.size).order(ByteOrder.BIG_ENDIAN)
            .putShort(frame.channelId.toShort())
            .put(frame.flags.toByte())
            .putInt(frame.payload.size)
            .put(frame.payload)
            .array()
    }

    @Synchronized
    fun feed(bytes: ByteArray): List<AaFrame> {
        pending.write(bytes)
        val all = pending.toByteArray()
        val result = mutableListOf<AaFrame>()
        var offset = 0
        while (all.size - offset >= 7) {
            val header = ByteBuffer.wrap(all, offset, 7).order(ByteOrder.BIG_ENDIAN)
            val channel = header.short.toInt() and 0xFFFF
            val flags = header.get().toInt() and 0xFF
            val length = header.int
            require(length in 0..maxFrameBytes) { "Invalid provisional frame length: $length" }
            if (all.size - offset - 7 < length) break
            result += AaFrame(channel, flags, all.copyOfRange(offset + 7, offset + 7 + length))
            offset += 7 + length
        }
        pending.reset()
        if (offset < all.size) pending.write(all, offset, all.size - offset)
        return result
    }

    fun reset() = synchronized(this) { pending.reset() }
}
