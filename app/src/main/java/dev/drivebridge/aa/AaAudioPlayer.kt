package dev.drivebridge.aa

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.atomic.AtomicBoolean

class AaAudioPlayer(
    sampleRate: Int = 48_000,
    channelCount: Int = 2,
    private val preferBluetooth: Boolean = true
) : AutoCloseable {
    private val running = AtomicBoolean(false)
    private val track: AudioTrack

    init {
        val channelMask = if (channelCount == 1) AudioFormat.CHANNEL_OUT_MONO else AudioFormat.CHANNEL_OUT_STEREO
        val min = AudioTrack.getMinBufferSize(sampleRate, channelMask, AudioFormat.ENCODING_PCM_16BIT)
            .coerceAtLeast(sampleRate * channelCount / 5)
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()
        val format = AudioFormat.Builder()
            .setSampleRate(sampleRate)
            .setChannelMask(channelMask)
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .build()
        track = AudioTrack.Builder().setAudioAttributes(attributes).setAudioFormat(format)
            .setBufferSizeInBytes(min).setTransferMode(AudioTrack.MODE_STREAM).build()
        // Android chooses the active route. The boolean is retained for settings/UI and does not
        // force an A2DP route, which is managed by the system's audio policy.
        @Suppress("UNUSED_VARIABLE") val routePreference = preferBluetooth
    }

    fun start() {
        if (running.compareAndSet(false, true)) track.play()
    }

    fun write(pcm: ByteArray) {
        if (!running.get()) start()
        var offset = 0
        while (offset < pcm.size && running.get()) {
            val count = track.write(pcm, offset, pcm.size - offset)
            if (count <= 0) break
            offset += count
        }
    }

    override fun close() {
        running.set(false)
        runCatching { track.pause(); track.flush(); track.stop() }
        track.release()
    }
}
