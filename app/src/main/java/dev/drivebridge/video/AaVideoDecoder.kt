package dev.drivebridge.video

import android.media.MediaCodec
import android.media.MediaFormat
import android.view.Surface
import java.nio.ByteBuffer

class AaVideoDecoder(private val surface: Surface, private val mime: String = MediaFormat.MIMETYPE_VIDEO_AVC) : AutoCloseable {
    private var codec: MediaCodec? = null

    @Synchronized
    fun start(width: Int, height: Int) {
        check(codec == null) { "Decoder already started" }
        val format = MediaFormat.createVideoFormat(mime, width, height).apply {
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, width * height)
        }
        codec = MediaCodec.createDecoderByType(mime).apply {
            configure(format, surface, null, 0)
            start()
        }
    }

    @Synchronized
    fun queueAccessUnit(data: ByteArray, presentationTimeUs: Long, flags: Int = 0) {
        val decoder = codec ?: error("Decoder has not been started")
        val inputIndex = decoder.dequeueInputBuffer(0)
        if (inputIndex >= 0) {
            val input: ByteBuffer = decoder.getInputBuffer(inputIndex) ?: return
            input.clear()
            if (data.size > input.remaining()) throw IllegalArgumentException("H.264 access unit exceeds input buffer")
            input.put(data)
            decoder.queueInputBuffer(inputIndex, 0, data.size, presentationTimeUs, flags)
        }
        val info = MediaCodec.BufferInfo()
        var output = decoder.dequeueOutputBuffer(info, 0)
        while (output >= 0) {
            decoder.releaseOutputBuffer(output, true)
            output = decoder.dequeueOutputBuffer(info, 0)
        }
    }

    @Synchronized
    override fun close() {
        codec?.runCatching { stop() }
        codec?.release()
        codec = null
    }
}
