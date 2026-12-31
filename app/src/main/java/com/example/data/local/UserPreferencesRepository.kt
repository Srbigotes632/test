package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.root.MessageChannel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.jarvisDataStore by preferencesDataStore(name = "jarvis_preferences")

data class UserPreferences(
    val ttsEnabled: Boolean = true,
    val requireWakeWord: Boolean = false,
    val unlockPin: String = "",
    val preferRootDirectCall: Boolean = true,
    val preferredMessageChannel: MessageChannel = MessageChannel.WHATSAPP,
    val hapticsEnabled: Boolean = true,
    val previewModeOnly: Boolean = false
)

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val TTS_ENABLED = booleanPreferencesKey("tts_enabled")
        val REQUIRE_WAKE_WORD = booleanPreferencesKey("require_wake_word")
        val UNLOCK_PIN = stringPreferencesKey("unlock_pin")
        val PREFER_ROOT_CALL = booleanPreferencesKey("prefer_root_call")
        val PREFERRED_MSG_CHANNEL = stringPreferencesKey("preferred_msg_channel")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val PREVIEW_MODE_ONLY = booleanPreferencesKey("preview_mode_only")
    }

    val preferencesFlow: Flow<UserPreferences> = context.jarvisDataStore.data.map { prefs ->
        val channelName = prefs[Keys.PREFERRED_MSG_CHANNEL] ?: MessageChannel.WHATSAPP.name
        val channel = runCatching { MessageChannel.valueOf(channelName) }.getOrDefault(MessageChannel.WHATSAPP)
        UserPreferences(
            ttsEnabled = prefs[Keys.TTS_ENABLED] ?: true,
            requireWakeWord = prefs[Keys.REQUIRE_WAKE_WORD] ?: false,
            unlockPin = prefs[Keys.UNLOCK_PIN].orEmpty(),
            preferRootDirectCall = prefs[Keys.PREFER_ROOT_CALL] ?: true,
            preferredMessageChannel = channel,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            previewModeOnly = prefs[Keys.PREVIEW_MODE_ONLY] ?: false
        )
    }

    suspend fun setTtsEnabled(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.TTS_ENABLED] = enabled }
    }

    suspend fun setRequireWakeWord(required: Boolean) {
        context.jarvisDataStore.edit { it[Keys.REQUIRE_WAKE_WORD] = required }
    }

    suspend fun setUnlockPin(pin: String) {
        context.jarvisDataStore.edit { it[Keys.UNLOCK_PIN] = pin.filter { ch -> ch.isLetterOrDigit() } }
    }

    suspend fun setPreferRootDirectCall(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.PREFER_ROOT_CALL] = enabled }
    }

    suspend fun setPreferredMessageChannel(channel: MessageChannel) {
        context.jarvisDataStore.edit { it[Keys.PREFERRED_MSG_CHANNEL] = channel.name }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setPreviewModeOnly(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.PREVIEW_MODE_ONLY] = enabled }
    }
}
