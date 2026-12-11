package com.example.ai

import android.content.Context

/**
 * Local preference store for user-supplied Gemini API Key.
 * When present, ConditionModuleAgent calls Gemini REST API directly;
 * when empty or offline, it falls back seamlessly to the on-device parser.
 */
class GeminiApiKeyStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadApiKey(): String = prefs.getString(KEY_API, "").orEmpty().trim()

    fun saveApiKey(key: String) {
        prefs.edit().putString(KEY_API, key.trim()).apply()
    }

    fun clearApiKey() {
        prefs.edit().remove(KEY_API).apply()
    }

    fun hasApiKey(): Boolean = loadApiKey().isNotBlank()

    companion object {
        private const val PREFS_NAME = "stocky_gemini_agent_prefs"
        private const val KEY_API = "gemini_api_key"
    }
}
