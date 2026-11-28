package dev.drivebridge.video

import android.content.Context
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.view.Surface

class CarDisplay(context: Context) : AutoCloseable {
    private val displayManager = context.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
    private var virtualDisplay: VirtualDisplay? = null

    fun create(name: String, width: Int, height: Int, densityDpi: Int, surface: Surface): VirtualDisplay {
        require(width > 0 && height > 0 && densityDpi > 0)
        virtualDisplay?.release()
        return displayManager.createVirtualDisplay(
            name,
            width,
            height,
            densityDpi,
            surface,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY or DisplayManager.VIRTUAL_DISPLAY_FLAG_PUBLIC
        )?.also { virtualDisplay = it } ?: error("Unable to create virtual display")
    }

    override fun close() {
        virtualDisplay?.release()
        virtualDisplay = null
    }
}
