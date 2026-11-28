package dev.drivebridge.aa

data class AaVideoConfig(val width: Int = 1280, val height: Int = 720, val fps: Int = 30, val dpi: Int = 160)
data class AaServiceCapabilities(
    val videoSink: AaVideoConfig = AaVideoConfig(),
    val mediaAudio: Boolean = true,
    val guidanceAudio: Boolean = true,
    val systemAudio: Boolean = true,
    val microphoneSource: Boolean = true,
    val touchInput: Boolean = true,
    val nightModeSensor: Boolean = true,
    val drivingStatusSensor: Boolean = true,
    val locationSensor: Boolean = false
)

/** Capability model only. Wire message IDs/serialization are intentionally delegated to a verified AA driver. */
class AaServiceDiscovery(var capabilities: AaServiceCapabilities = AaServiceCapabilities()) {
    fun updateVideo(width: Int, height: Int, fps: Int, dpi: Int) {
        require(width > 0 && height > 0 && fps in 1..60 && dpi in 80..640)
        capabilities = capabilities.copy(videoSink = AaVideoConfig(width, height, fps, dpi))
    }
}
