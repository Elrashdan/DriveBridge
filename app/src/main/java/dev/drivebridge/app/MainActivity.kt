package dev.drivebridge.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import dev.drivebridge.diagnostics.DiagnosticLogger
import dev.drivebridge.ui.DriveBridgeRoot
import java.util.Locale

val LocalDiagnostics = compositionLocalOf<DiagnosticLogger> {
    error("DiagnosticLogger was not provided")
}

class MainActivity : AppCompatActivity() {
    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        (application as DriveBridgeApplication).diagnostics.info("Permissions", results.entries.joinToString { "${it.key}=${it.value}" })
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val logger = (application as DriveBridgeApplication).diagnostics
        setContent {
            val locale = resources.configuration.locales.get(0)?.language ?: Locale.getDefault().language
            val direction = if (locale == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr
            CompositionLocalProvider(
                LocalDiagnostics provides logger,
                LocalLayoutDirection provides direction
            ) {
                DriveBridgeRoot(
                    onRequestPermissions = {
                        val permissions = buildList {
                            add(android.Manifest.permission.ACCESS_FINE_LOCATION)
                            add(android.Manifest.permission.ACCESS_COARSE_LOCATION)
                            add(android.Manifest.permission.RECORD_AUDIO)
                            if (android.os.Build.VERSION.SDK_INT >= 33) {
                                add(android.Manifest.permission.POST_NOTIFICATIONS)
                                add(android.Manifest.permission.NEARBY_WIFI_DEVICES)
                            }
                        }
                        permissionLauncher.launch(permissions.toTypedArray())
                    },
                    onOpenAndroidAuto = {
                        val intent = packageManager.getLaunchIntentForPackage("com.google.android.projection.gearhead")
                            ?: Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=com.google.android.projection.gearhead"))
                        runCatching { startActivity(intent) }.onFailure { logger.error("AndroidAuto", it) }
                    },
                    onShareLogs = { shareLogs(logger) }
                )
            }
        }
    }

    private fun shareLogs(logger: DiagnosticLogger) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "DriveBridge diagnostic log")
            putExtra(Intent.EXTRA_TEXT, logger.exportText())
        }
        startActivity(Intent.createChooser(send, getString(dev.drivebridge.R.string.share_logs)))
    }
}
