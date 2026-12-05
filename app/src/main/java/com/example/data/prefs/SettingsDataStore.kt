package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "stickers_audio_settings"
)

/**
 * Preferencias de usuario persistidas localmente con DataStore.
 */
data class AppSettings(
    val maxStickerQuality: Boolean = true,
    val saveCopyToGallery: Boolean = false,
    val soundOnShare: Boolean = true,
    val maxAudioDurationSec: Int = 10
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val MAX_STICKER_QUALITY = booleanPreferencesKey("max_sticker_quality")
        val SAVE_COPY_TO_GALLERY = booleanPreferencesKey("save_copy_to_gallery")
        val SOUND_ON_SHARE = booleanPreferencesKey("sound_on_share")
        val MAX_AUDIO_DURATION_SEC = intPreferencesKey("max_audio_duration_sec")
    }

    val settingsFlow: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        AppSettings(
            maxStickerQuality = prefs[Keys.MAX_STICKER_QUALITY] ?: true,
            saveCopyToGallery = prefs[Keys.SAVE_COPY_TO_GALLERY] ?: false,
            soundOnShare = prefs[Keys.SOUND_ON_SHARE] ?: true,
            maxAudioDurationSec = (prefs[Keys.MAX_AUDIO_DURATION_SEC] ?: 10).coerceIn(5, 30)
        )
    }

    suspend fun setMaxStickerQuality(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.MAX_STICKER_QUALITY] = enabled }
    }

    suspend fun setSaveCopyToGallery(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.SAVE_COPY_TO_GALLERY] = enabled }
    }

    suspend fun setSoundOnShare(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.SOUND_ON_SHARE] = enabled }
    }

    suspend fun setMaxAudioDurationSec(seconds: Int) {
        context.settingsDataStore.edit {
            it[Keys.MAX_AUDIO_DURATION_SEC] = seconds.coerceIn(5, 30)
        }
    }
}
