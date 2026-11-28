package dev.drivebridge.link

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class CarProtocolTest {
    @Test fun frameRoundTrip() {
        val payload = byteArrayOf(1, 2, 3, 4)
        val decoded = CarProtocol.decode(CarProtocol.encode(CarProtocol.VIDEO_FRAME, payload))
        assertEquals(CarProtocol.VIDEO_FRAME, decoded.type)
        assertArrayEquals(payload, decoded.payload)
    }

    @Test fun streamDecoderHandlesFragmentedFrames() {
        val first = CarProtocol.encode(CarProtocol.HEARTBEAT, byteArrayOf(7))
        val second = CarProtocol.encode(CarProtocol.APP_STATUS, byteArrayOf(8, 9))
        val decoder = CarProtocol.StreamDecoder()
        assertEquals(0, decoder.feed(first.copyOfRange(0, 5)).size)
        val parsed = decoder.feed(first.copyOfRange(5, first.size) + second)
        assertEquals(2, parsed.size)
        assertEquals(CarProtocol.HEARTBEAT, parsed[0].type)
        assertEquals(CarProtocol.APP_STATUS, parsed[1].type)
    }

    @Test fun touchPayloadRoundTrip() {
        val event = CarProtocol.TouchEvent(1, 125.5f, 42.25f)
        val actual = CarProtocol.decodeTouch(CarProtocol.encodeTouch(event))
        assertEquals(event.action, actual.action)
        assertEquals(event.x, actual.x, 0.001f)
        assertEquals(event.y, actual.y, 0.001f)
    }
}
