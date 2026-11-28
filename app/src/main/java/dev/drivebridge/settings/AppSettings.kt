package dev.drivebridge.settings

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first

private val Context.settingsDataStore by preferencesDataStore(name = "drivebridge_settings")

data class AppSettings(
    val resolution: String = "1280x720",
    val customWidth: Int = 1280,
    val customHeight: Int = 720,
    val densityDpi: Int = 160,
    val fps: Int = 30,
    val orientation: String = "landscape",
    val fillMode: String = "fit",
    val audioRoute: String = "phone",
    val aaHost: String = "127.0.0.1",
    val aaPort: Int = 5288,
    val tlsRole: String = "auto",
    val language: String = "system"
)

class SettingsRepository(private val context: Context) {
    private object Keys {
        val resolution = stringPreferencesKey("resolution")
        val width = intPreferencesKey("custom_width")
        val height = intPreferencesKey("custom_height")
        val density = intPreferencesKey("density_dpi")
        val fps = intPreferencesKey("fps")
        val orientation = stringPreferencesKey("orientation")
        val fill = stringPreferencesKey("fill_mode")
        val audio = stringPreferencesKey("audio_route")
        val host = stringPreferencesKey("aa_host")
        val port = intPreferencesKey("aa_port")
        val tls = stringPreferencesKey("tls_role")
        val language = stringPreferencesKey("language")
    }

    val settings: Flow<AppSettings> = context.settingsDataStore.data.map { p ->
        AppSettings(
            resolution = p[Keys.resolution] ?: "1280x720",
            customWidth = p[Keys.width] ?: 1280,
            customHeight = p[Keys.height] ?: 720,
            densityDpi = p[Keys.density] ?: 160,
            fps = p[Keys.fps] ?: 30,
            orientation = p[Keys.orientation] ?: "landscape",
            fillMode = p[Keys.fill] ?: "fit",
            audioRoute = p[Keys.audio] ?: "phone",
            aaHost = p[Keys.host] ?: "127.0.0.1",
            aaPort = p[Keys.port] ?: 5288,
            tlsRole = p[Keys.tls] ?: "auto",
            language = p[Keys.language] ?: "system"
        )
    }

    suspend fun update(transform: (AppSettings) -> AppSettings) {
        val current = settings.first()
        val next = transform(current)
        context.settingsDataStore.edit { p ->
            p[Keys.resolution] = next.resolution
            p[Keys.width] = next.customWidth
            p[Keys.height] = next.customHeight
            p[Keys.density] = next.densityDpi
            p[Keys.fps] = next.fps
            p[Keys.orientation] = next.orientation
            p[Keys.fill] = next.fillMode
            p[Keys.audio] = next.audioRoute
            p[Keys.host] = next.aaHost
            p[Keys.port] = next.aaPort
            p[Keys.tls] = next.tlsRole
            p[Keys.language] = next.language
        }
    }
}
