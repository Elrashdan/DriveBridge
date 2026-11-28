package dev.drivebridge.link

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dev.drivebridge.app.DriveBridgeApplication

class UsbAccessoryReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val logger = (context.applicationContext as? DriveBridgeApplication)?.diagnostics
        logger?.info("USB", "Accessory broadcast: ${intent.action}. Waiting for user permission before opening the accessory.")
    }
}
