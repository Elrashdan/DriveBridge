package dev.drivebridge.aa

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong

/** Session watchdog utility. A real AA driver must call onVideoFrame and wire reconnectSession. */
class AaSessionMonitor(
    private val scope: CoroutineScope,
    private val noFrameTimeoutMs: Long = 8_000,
    private val reconnectWindowMs: Long = 120_000,
    private val reconnectSession: suspend () -> Boolean,
    private val onFailure: (String) -> Unit
) {
    private val lastFrameAt = AtomicLong(System.currentTimeMillis())
    private var job: Job? = null

    fun onVideoFrame() { lastFrameAt.set(System.currentTimeMillis()) }

    fun start() {
        if (job != null) return
        job = scope.launch {
            val startedAt = System.currentTimeMillis()
            while (System.currentTimeMillis() - startedAt < reconnectWindowMs) {
                delay(2_000)
                if (System.currentTimeMillis() - lastFrameAt.get() > noFrameTimeoutMs) {
                    val recovered = runCatching { reconnectSession() }.getOrDefault(false)
                    if (recovered) lastFrameAt.set(System.currentTimeMillis())
                }
            }
            onFailure("Reconnect window expired")
            job = null
        }
    }

    fun stop() { job?.cancel(); job = null }
}
