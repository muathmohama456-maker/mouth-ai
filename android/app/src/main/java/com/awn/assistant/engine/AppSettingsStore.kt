package com.awn.assistant.engine

import android.content.Context

data class AppSettings(
    val speakReplies: Boolean = true,
    val directCallEnabled: Boolean = false,
    val autoListenOnLaunch: Boolean = false,
    val speechLocale: String = "ar-JO",
    val geminiApiKey: String = ""
)

class AppSettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("awn_settings", Context.MODE_PRIVATE)

    fun load(): AppSettings = AppSettings(
        speakReplies = prefs.getBoolean("speak_replies", true),
        directCallEnabled = prefs.getBoolean("direct_call", false),
        autoListenOnLaunch = prefs.getBoolean("auto_listen", false),
        speechLocale = prefs.getString("speech_locale", "ar-JO") ?: "ar-JO",
        geminiApiKey = prefs.getString("gemini_api_key", "") ?: ""
    )

    fun save(settings: AppSettings) {
        prefs.edit()
            .putBoolean("speak_replies", settings.speakReplies)
            .putBoolean("direct_call", settings.directCallEnabled)
            .putBoolean("auto_listen", settings.autoListenOnLaunch)
            .putString("speech_locale", settings.speechLocale)
            .putString("gemini_api_key", settings.geminiApiKey.trim())
            .apply()
    }
}
