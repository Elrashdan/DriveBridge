package dev.drivebridge.aa

import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean

class AaMicCapture(
    private val sampleRate: Int = 16_000,
    private val onPcm: (ByteArray, Int) -> Unit
) : AutoCloseable {
    private val running = AtomicBoolean(false)
    private var recorder: AudioRecord? = null

    suspend fun start() = withContext(Dispatchers.IO) {
        if (!running.compareAndSet(false, true)) return@withContext
        val minBuffer = AudioRecord.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        require(minBuffer > 0) { "AudioRecord is not supported on this device" }
        val instance = AudioRecord(
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            minBuffer * 2
        )
        recorder = instance
        try {
            instance.startRecording()
            val buffer = ByteArray(minBuffer.coerceAtLeast(1024))
            while (running.get()) {
                val count = instance.read(buffer, 0, buffer.size)
                if (count > 0) onPcm(buffer.copyOf(count), sampleRate)
            }
        } finally {
            runCatching { instance.stop() }
            instance.release()
            recorder = null
        }
    }

    override fun close() {
        running.set(false)
        runCatching { recorder?.stop() }
    }
}
