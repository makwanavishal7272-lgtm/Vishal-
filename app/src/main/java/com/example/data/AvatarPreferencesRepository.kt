package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

private val Context.avatarDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "vishal_avatar_preferences"
)

class AvatarPreferencesRepository(
    private val appContext: Context
) {
    val avatarPreferenceFlow: Flow<AvatarPreference> = appContext.avatarDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                Log.w(TAG, "Error reading avatar preferences; falling back to defaults.", exception)
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            AvatarPreference(
                selectedPreset = AvatarPreset.fromId(prefs[KEY_SELECTED_AVATAR_ID]),
                customAvatarPath = prefs[KEY_CUSTOM_AVATAR_PATH],
                customAvatarName = prefs[KEY_CUSTOM_AVATAR_NAME].orEmpty(),
                customAvatarUpdatedAt = prefs[KEY_CUSTOM_AVATAR_UPDATED_AT] ?: 0L,
                voiceConversationEnabled = prefs[KEY_VOICE_CONVERSATION_ENABLED] ?: false
            )
        }

    suspend fun selectPreset(preset: AvatarPreset) {
        appContext.avatarDataStore.edit { prefs ->
            prefs[KEY_SELECTED_AVATAR_ID] = preset.id
        }
    }

    suspend fun setVoiceConversationEnabled(enabled: Boolean) {
        appContext.avatarDataStore.edit { prefs ->
            prefs[KEY_VOICE_CONVERSATION_ENABLED] = enabled
        }
    }

    suspend fun updateCustomAvatarName(name: String) {
        val cleaned = name.trim().take(40)
        appContext.avatarDataStore.edit { prefs ->
            prefs[KEY_CUSTOM_AVATAR_NAME] = cleaned
        }
    }

    /**
     * Copies and safely downsamples a user-picked photo (from the zero-permission Android Photo Picker)
     * into app-internal storage so it persists cleanly across restarts without storage permissions.
     */
    suspend fun saveCustomAvatarFromUri(
        sourceUri: Uri,
        customName: String? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = decodeDownsampledBitmap(sourceUri, MAX_AVATAR_DIMENSION_PX)
                ?: throw IllegalStateException("Could not decode the selected image.")

            val avatarDir = File(appContext.filesDir, AVATAR_DIR_NAME).apply {
                if (!exists()) mkdirs()
            }

            val timestamp = System.currentTimeMillis()
            val outFile = File(avatarDir, "custom_avatar_$timestamp.jpg")
            FileOutputStream(outFile).use { stream ->
                val ok = bitmap.compress(Bitmap.CompressFormat.JPEG, 90, stream)
                if (!ok) throw IOException("Failed to compress avatar photo.")
            }
            bitmap.recycle()

            // Remove stale previous custom avatar files to keep internal storage clean
            avatarDir.listFiles()
                ?.filter { it.name != outFile.name && it.name.startsWith("custom_avatar_") }
                ?.forEach { runCatching { it.delete() } }

            appContext.avatarDataStore.edit { prefs ->
                prefs[KEY_CUSTOM_AVATAR_PATH] = outFile.absolutePath
                prefs[KEY_CUSTOM_AVATAR_UPDATED_AT] = timestamp
                prefs[KEY_SELECTED_AVATAR_ID] = AvatarPreset.CUSTOM.id
                if (!customName.isNullOrBlank()) {
                    prefs[KEY_CUSTOM_AVATAR_NAME] = customName.trim().take(40)
                }
            }

            outFile.absolutePath
        }
    }

    private fun decodeDownsampledBitmap(uri: Uri, maxDimPx: Int): Bitmap? {
        val resolver = appContext.contentResolver
        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOptions)
        }

        val srcWidth = boundsOptions.outWidth
        val srcHeight = boundsOptions.outHeight
        if (srcWidth <= 0 || srcHeight <= 0) return null

        var inSampleSize = 1
        while ((srcWidth / inSampleSize) > maxDimPx * 2 || (srcHeight / inSampleSize) > maxDimPx * 2) {
            inSampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply {
            this.inSampleSize = inSampleSize
        }
        val decoded = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        } ?: return null

        val maxCurrent = maxOf(decoded.width, decoded.height)
        if (maxCurrent <= maxDimPx) return decoded

        val scale = maxDimPx.toFloat() / maxCurrent.toFloat()
        val targetW = (decoded.width * scale).toInt().coerceAtLeast(1)
        val targetH = (decoded.height * scale).toInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(decoded, targetW, targetH, true)
        if (scaled !== decoded) {
            decoded.recycle()
        }
        return scaled
    }

    private companion object {
        const val TAG = "AvatarPreferencesRepo"
        const val AVATAR_DIR_NAME = "avatars"
        const val MAX_AVATAR_DIMENSION_PX = 768

        val KEY_SELECTED_AVATAR_ID = stringPreferencesKey("selected_avatar_id")
        val KEY_CUSTOM_AVATAR_PATH = stringPreferencesKey("custom_avatar_path")
        val KEY_CUSTOM_AVATAR_NAME = stringPreferencesKey("custom_avatar_name")
        val KEY_CUSTOM_AVATAR_UPDATED_AT = longPreferencesKey("custom_avatar_updated_at")
        val KEY_VOICE_CONVERSATION_ENABLED = booleanPreferencesKey("voice_conversation_enabled")
    }
}
