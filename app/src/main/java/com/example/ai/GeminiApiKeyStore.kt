package com.example.ai

import android.content.Context

/**
 * Local preference store for user-supplied Gemini API Key encrypted via AndroidKeyStore (AES-256-GCM).
 * Automatically upgrades any legacy plaintext key on read.
 */
class GeminiApiKeyStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadApiKey(): String {
        val raw = prefs.getString(KEY_API, "").orEmpty().trim()
        if (raw.isEmpty()) return ""
        val plain = AndroidKeyStoreCipher.decrypt(raw).trim()
        if (plain.isNotEmpty() && !AndroidKeyStoreCipher.isEncryptedPayload(raw)) {
            saveApiKey(plain)
        }
        return plain
    }

    fun saveApiKey(key: String) {
        val clean = key.trim()
        if (clean.isEmpty()) {
            clearApiKey()
            return
        }
        val encrypted = AndroidKeyStoreCipher.encrypt(clean)
        prefs.edit().putString(KEY_API, encrypted).apply()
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
