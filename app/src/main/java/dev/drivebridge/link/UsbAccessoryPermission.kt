package dev.drivebridge.link

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.hardware.usb.UsbManager
import android.os.Build

object UsbAccessoryPermission {
    const val ACTION_USB_PERMISSION = "dev.drivebridge.USB_ACCESSORY_PERMISSION"

    fun request(context: Context): String {
        val manager = context.getSystemService(Context.USB_SERVICE) as UsbManager
        val accessory = manager.accessoryList?.firstOrNull()
            ?: return "No USB accessory is attached yet. Connect the phone to the car screen first."
        if (manager.hasPermission(accessory)) return "USB accessory permission is already granted."
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0
        val permissionIntent = PendingIntent.getBroadcast(
            context,
            4107,
            Intent(context, UsbPermissionReceiver::class.java).setAction(ACTION_USB_PERMISSION),
            flags
        )
        manager.requestPermission(accessory, permissionIntent)
        return "Android permission request opened. Approve the USB accessory prompt."
    }
}
