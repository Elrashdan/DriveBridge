package dev.drivebridge.link

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.hardware.usb.UsbManager
import dev.drivebridge.app.DriveBridgeApplication
import dev.drivebridge.service.UsbLinkForegroundService

class UsbPermissionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val granted = intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)
        val logger = (context.applicationContext as? DriveBridgeApplication)?.diagnostics
        logger?.info("USB", "Accessory permission result: $granted")
        if (granted) {
            runCatching {
                val serviceIntent = Intent(context, UsbLinkForegroundService::class.java).setAction(UsbLinkForegroundService.ACTION_START)
                if (android.os.Build.VERSION.SDK_INT >= 26) context.startForegroundService(serviceIntent) else context.startService(serviceIntent)
            }.onFailure { logger?.error("USB", it) }
        }
    }
}
