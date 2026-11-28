package dev.drivebridge.aa

import org.junit.Assert.assertEquals
import org.junit.Test

class AaProtobufTest {
    @Test fun varintRoundTrip() {
        val value = 987654L
        val (decoded, nextOffset) = AaProtobuf.readVarint(AaProtobuf.encodeVarint(value), 0)
        assertEquals(value, decoded)
        assertEquals(AaProtobuf.encodeVarint(value).size, nextOffset)
    }
}
