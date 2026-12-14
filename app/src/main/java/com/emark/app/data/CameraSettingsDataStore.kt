package com.emark.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.cameraSettingsDataStore by preferencesDataStore(
    name = "emark_camera_settings",
    produceMigrations = { context ->
        listOf(SharedPreferencesMigration(context, "camera_preferences"))
    }
)

data class PersistedCameraSettings(
    val gridEnabled: Boolean = false,
    val timerSeconds: Int = 0,
    val shutterSoundEnabled: Boolean = false,
    val photoResolution: String = "4K",
    val photoAspectRatio: String = "3:4",
    val flashMode: String = "OFF"
)

// Camera capture preferences are migrated once from the legacy camera_preferences file.
class CameraSettingsDataStore(context: Context) {
    private val store: DataStore<Preferences> = context.applicationContext.cameraSettingsDataStore

    val settings: Flow<PersistedCameraSettings> = store.data.map { prefs ->
        PersistedCameraSettings(
            gridEnabled = prefs[Keys.GRID_ENABLED] ?: false,
            timerSeconds = (prefs[Keys.TIMER_SECONDS] ?: 0)
                .takeIf { it in listOf(0, 3, 5, 10) } ?: 0,
            shutterSoundEnabled = prefs[Keys.SHUTTER_SOUND_ENABLED] ?: false,
            photoResolution = (prefs[Keys.PHOTO_RESOLUTION] ?: "4K")
                .takeIf { it == "4K" || it == "12MP" } ?: "4K",
            photoAspectRatio = normalizeRatio(prefs[Keys.PHOTO_ASPECT_RATIO] ?: "3:4"),
            flashMode = (prefs[Keys.FLASH_MODE] ?: "OFF")
                .takeIf { it in listOf("AUTO", "ON", "OFF") } ?: "OFF"
        )
    }

    suspend fun setGridEnabled(value: Boolean) {
        store.edit { it[Keys.GRID_ENABLED] = value }
    }

    suspend fun setTimerSeconds(value: Int) {
        store.edit { it[Keys.TIMER_SECONDS] = value.takeIf { v -> v in listOf(0, 3, 5, 10) } ?: 0 }
    }

    suspend fun setShutterSoundEnabled(value: Boolean) {
        store.edit { it[Keys.SHUTTER_SOUND_ENABLED] = value }
    }

    suspend fun setPhotoResolution(value: String) {
        val safeValue = value.takeIf { it == "4K" || it == "12MP" } ?: "4K"
        store.edit { it[Keys.PHOTO_RESOLUTION] = safeValue }
    }

    suspend fun setPhotoAspectRatio(value: String) {
        val safeValue = normalizeRatio(value).takeIf { it in listOf("3:4", "9:16", "1:1", "FULL") } ?: "3:4"
        store.edit { it[Keys.PHOTO_ASPECT_RATIO] = safeValue }
    }

    suspend fun setFlashMode(value: String) {
        val safeValue = value.takeIf { it in listOf("AUTO", "ON", "OFF") } ?: "OFF"
        store.edit { it[Keys.FLASH_MODE] = safeValue }
    }

    private object Keys {
        val GRID_ENABLED = booleanPreferencesKey("grid_enabled")
        val TIMER_SECONDS = intPreferencesKey("timer_seconds")
        val SHUTTER_SOUND_ENABLED = booleanPreferencesKey("shutter_sound_enabled")
        val PHOTO_RESOLUTION = stringPreferencesKey("photo_resolution")
        val PHOTO_ASPECT_RATIO = stringPreferencesKey("photo_aspect_ratio")
        val FLASH_MODE = stringPreferencesKey("flash_mode")
    }

    private companion object {
        fun normalizeRatio(value: String): String = when (value) {
            "4:3" -> "3:4"
            "16:9" -> "9:16"
            else -> value
        }
    }
}
