package dev.drivebridge.diagnostics

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentLinkedDeque

class DiagnosticLogger(context: Context) {
    private val logFile = File(context.filesDir, "drivebridge.log")
    private val ring = ConcurrentLinkedDeque<String>()
    private val lock = Any()
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US)

    fun info(tag: String, message: String) = append("INFO", tag, message)
    fun warn(tag: String, message: String) = append("WARN", tag, message)
    fun error(tag: String, throwable: Throwable) = append("ERROR", tag, "${throwable.javaClass.simpleName}: ${throwable.message}")
    fun error(tag: String, message: String) = append("ERROR", tag, message)

    private fun append(level: String, tag: String, message: String) {
        val line = "${dateFormat.format(Date())} $level/$tag: $message"
        ring.addLast(line)
        while (ring.size > 800) ring.pollFirst()
        synchronized(lock) {
            runCatching {
                logFile.appendText(line + "\n")
                if (logFile.length() > 2_000_000) {
                    val keep = logFile.readLines().takeLast(500)
                    logFile.writeText(keep.joinToString("\n", postfix = "\n"))
                }
            }
        }
    }

    fun exportText(): String = ring.joinToString("\n").ifBlank { "DriveBridge: no diagnostic events recorded." }
    fun logFile(): File = logFile
}

class ProtocolSniffer(private val logger: DiagnosticLogger) {
    fun capture(direction: String, bytes: ByteArray) {
        val hex = bytes.take(512).joinToString(" ") { "%02X".format(it) }
        logger.info("Sniffer", "$direction ${bytes.size} bytes: $hex${if (bytes.size > 512) " …" else ""}")
    }
}
