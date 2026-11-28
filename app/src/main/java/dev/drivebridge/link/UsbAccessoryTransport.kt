package dev.drivebridge.link

import android.content.Context
import android.hardware.usb.UsbAccessory
import android.hardware.usb.UsbManager
import android.os.ParcelFileDescriptor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.concurrent.atomic.AtomicBoolean

class UsbAccessoryTransport(context: Context) : CarTransport {
    private val manager = context.getSystemService(Context.USB_SERVICE) as UsbManager
    private var descriptor: ParcelFileDescriptor? = null
    private var input: FileInputStream? = null
    private var output: FileOutputStream? = null
    private val alive = AtomicBoolean(false)
    private var currentAccessory: UsbAccessory? = null
    override val isAlive: Boolean get() = alive.get()

    override suspend fun open() = withContext(Dispatchers.IO) {
        if (alive.get()) return@withContext
        val accessory = manager.accessoryList?.firstOrNull()
            ?: throw TransportUnavailableException("No USB accessory is attached")
        if (!manager.hasPermission(accessory)) {
            throw TransportUnavailableException("USB accessory permission has not been granted. Reconnect the accessory and approve the Android permission prompt.")
        }
        val pfd = manager.openAccessory(accessory)
            ?: throw TransportUnavailableException("Android could not open the USB accessory")
        descriptor = pfd
        input = FileInputStream(pfd.fileDescriptor)
        output = FileOutputStream(pfd.fileDescriptor)
        currentAccessory = accessory
        alive.set(true)
    }

    override suspend fun read(maxBytes: Int): ByteArray? = withContext(Dispatchers.IO) {
        val stream = input ?: throw TransportUnavailableException("USB transport is not open")
        val buffer = ByteArray(maxBytes.coerceIn(1, 1024 * 1024))
        val count = stream.read(buffer)
        if (count < 0) null else buffer.copyOf(count)
    }

    override suspend fun write(data: ByteArray) = withContext(Dispatchers.IO) {
        val stream = output ?: throw TransportUnavailableException("USB transport is not open")
        stream.write(data)
        stream.flush()
    }

    /** Hold resources briefly after a detach event to tolerate transient USB renegotiation. */
    suspend fun onDetached() {
        delay(30_000)
        close()
    }

    override fun close() {
        alive.set(false)
        runCatching { input?.close() }
        runCatching { output?.close() }
        runCatching { descriptor?.close() }
        input = null
        output = null
        descriptor = null
        currentAccessory = null
    }
}
