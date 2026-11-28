package dev.drivebridge.diagnostics

import java.util.concurrent.atomic.AtomicLong

class FpsCounter {
    private var windowStart = System.nanoTime()
    private val frames = AtomicLong(0)
    @Volatile var fps: Double = 0.0
        private set

    fun onFrame() {
        val count = frames.incrementAndGet()
        val now = System.nanoTime()
        val elapsed = now - windowStart
        if (elapsed >= 1_000_000_000L) {
            fps = count * 1_000_000_000.0 / elapsed
            frames.set(0)
            windowStart = now
        }
    }
}

data class PerformanceSnapshot(val decodedFps: Double, val encodedFps: Double, val droppedFrames: Long, val reconnects: Int)
