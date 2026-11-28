package dev.drivebridge.app

import android.app.Application
import dev.drivebridge.diagnostics.DiagnosticLogger

class DriveBridgeApplication : Application() {
    lateinit var diagnostics: DiagnosticLogger
        private set

    override fun onCreate() {
        super.onCreate()
        diagnostics = DiagnosticLogger(this)
    }
}
