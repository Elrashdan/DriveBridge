package dev.drivebridge.video

import android.media.MediaCodec
import android.media.MediaFormat
import android.view.Surface

class CarVideoEncoder(
    private val width: Int,
    private val height: Int,
    private val fps: Int,
    private val bitrate: Int = 4_000_000,
    private val onEncodedFrame: (ByteArray, Long, Int) -> Unit
) : AutoCloseable {
    private var codec: MediaCodec? = null
    private var inputSurface: Surface? = null

    fun start(): Surface {
        check(codec == null) { "Encoder already started" }
        val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfoCompat.COLOR_FORMAT_SURFACE)
            setInteger(MediaFormat.KEY_BIT_RATE, bitrate)
            setInteger(MediaFormat.KEY_FRAME_RATE, fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 2)
            setInteger(MediaFormat.KEY_PROFILE, MediaCodecInfoCompat.AVC_BASELINE_PROFILE)
        }
        val encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        try {
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        } catch (first: Exception) {
            encoder.release()
            val fallback = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfoCompat.COLOR_FORMAT_SURFACE)
                setInteger(MediaFormat.KEY_BIT_RATE, bitrate)
                setInteger(MediaFormat.KEY_FRAME_RATE, fps)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 2)
            }
            val retry = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            retry.configure(fallback, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            inputSurface = retry.createInputSurface()
            retry.start()
            codec = retry
            return inputSurface!!
        }
        inputSurface = encoder.createInputSurface()
        encoder.start()
        codec = encoder
        return inputSurface!!
    }

    fun drain() {
        val encoder = codec ?: return
        val info = MediaCodec.BufferInfo()
        var index = encoder.dequeueOutputBuffer(info, 0)
        while (index >= 0) {
            val buffer = encoder.getOutputBuffer(index)
            if (buffer != null && info.size > 0) {
                val bytes = ByteArray(info.size)
                buffer.position(info.offset)
                buffer.limit(info.offset + info.size)
                buffer.get(bytes)
                onEncodedFrame(bytes, info.presentationTimeUs, info.flags)
            }
            encoder.releaseOutputBuffer(index, false)
            index = encoder.dequeueOutputBuffer(info, 0)
        }
    }

    override fun close() {
        inputSurface?.release()
        inputSurface = null
        codec?.runCatching { stop() }
        codec?.release()
        codec = null
    }

    private object MediaCodecInfoCompat {
        const val COLOR_FORMAT_SURFACE = 0x7F000789
        const val AVC_BASELINE_PROFILE = 1
    }
}
