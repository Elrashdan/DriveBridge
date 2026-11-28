package dev.drivebridge.aa

/** Minimal protobuf wire primitives. Message field numbers must come from a verified AA schema. */
object AaProtobuf {
    fun encodeVarint(value: Long): ByteArray {
        var v = value
        val out = ArrayList<Byte>()
        while (v and -128L != 0L) {
            out += ((v and 0x7FL) or 0x80L).toByte()
            v = v ushr 7
        }
        out += v.toByte()
        return out.toByteArray()
    }

    fun encodeInt(fieldNumber: Int, value: Long): ByteArray =
        encodeVarint((fieldNumber.toLong() shl 3) or 0L) + encodeVarint(value)

    fun encodeBytes(fieldNumber: Int, value: ByteArray): ByteArray =
        encodeVarint((fieldNumber.toLong() shl 3) or 2L) + encodeVarint(value.size.toLong()) + value

    fun readVarint(data: ByteArray, offset: Int): Pair<Long, Int> {
        var result = 0L
        var shift = 0
        var index = offset
        while (index < data.size && shift < 64) {
            val b = data[index].toInt() and 0xFF
            result = result or ((b and 0x7F).toLong() shl shift)
            index++
            if (b and 0x80 == 0) return result to index
            shift += 7
        }
        throw IllegalArgumentException("Truncated or oversized protobuf varint")
    }

    fun fields(data: ByteArray): Sequence<Pair<Int, Any>> = sequence {
        var offset = 0
        while (offset < data.size) {
            val (tag, afterTag) = readVarint(data, offset)
            offset = afterTag
            val field = (tag ushr 3).toInt()
            when ((tag and 7).toInt()) {
                0 -> {
                    val (value, next) = readVarint(data, offset)
                    offset = next
                    yield(field to value)
                }
                2 -> {
                    val (length, next) = readVarint(data, offset)
                    offset = next
                    require(length >= 0 && length <= data.size - offset) { "Invalid protobuf length" }
                    val end = offset + length.toInt()
                    yield(field to data.copyOfRange(offset, end))
                    offset = end
                }
                1 -> {
                    require(data.size - offset >= 8)
                    yield(field to data.copyOfRange(offset, offset + 8)); offset += 8
                }
                5 -> {
                    require(data.size - offset >= 4)
                    yield(field to data.copyOfRange(offset, offset + 4)); offset += 4
                }
                else -> throw IllegalArgumentException("Unsupported protobuf wire type")
            }
        }
    }
}
