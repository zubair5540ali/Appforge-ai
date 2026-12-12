package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.security.InputSanitizer
import com.example.data.security.KeystoreCrypto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.appForgeDataStore: DataStore<Preferences> by preferencesDataStore(name = "appforge_prefs")

data class SessionToken(
    val uid: String,
    val sessionVersion: Long,
    val expiresAt: Long,
)

class PreferencesManager(private val context: Context) {
    private object Keys {
        val SESSION_TOKEN = stringPreferencesKey("session_token_enc")
        val LEGACY_SESSION_UID = stringPreferencesKey("session_uid")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val WORKER_URL_ENC = stringPreferencesKey("worker_url_enc")
    }

    val sessionToken: Flow<SessionToken?> = context.appForgeDataStore.data.map { prefs ->
        val raw = prefs[Keys.SESSION_TOKEN] ?: return@map null
        val decrypted = KeystoreCrypto.decrypt(raw) ?: return@map null
        parseSessionToken(decrypted)
    }

    val sessionUid: Flow<String?> = sessionToken.map { it?.uid }

    val darkMode: Flow<Boolean> = context.appForgeDataStore.data.map { it[Keys.DARK_MODE] ?: true }
    val languageCode: Flow<String> = context.appForgeDataStore.data.map { it[Keys.LANGUAGE_CODE] ?: "en" }
    val onboardingDone: Flow<Boolean> = context.appForgeDataStore.data.map { it[Keys.ONBOARDING_DONE] ?: false }

    val workerEndpointUrl: Flow<String> = context.appForgeDataStore.data.map { prefs ->
        val encrypted = prefs[Keys.WORKER_URL_ENC] ?: return@map ""
        val decrypted = KeystoreCrypto.decrypt(encrypted) ?: return@map ""
        InputSanitizer.validateWorkerUrl(decrypted).getOrDefault("")
    }

    suspend fun setSession(uid: String, sessionVersion: Long, ttlMillis: Long = DEFAULT_SESSION_TTL_MS) {
        val expiresAt = System.currentTimeMillis() + ttlMillis
        val payload = "$uid|$sessionVersion|$expiresAt"
        val encrypted = KeystoreCrypto.encrypt(payload)
        context.appForgeDataStore.edit { prefs ->
            prefs.remove(Keys.LEGACY_SESSION_UID)
            prefs[Keys.SESSION_TOKEN] = encrypted
        }
    }

    suspend fun clearSession() {
        context.appForgeDataStore.edit { prefs ->
            prefs.remove(Keys.LEGACY_SESSION_UID)
            prefs.remove(Keys.SESSION_TOKEN)
        }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.appForgeDataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun setLanguageCode(code: String) {
        context.appForgeDataStore.edit { it[Keys.LANGUAGE_CODE] = code }
    }

    suspend fun setOnboardingDone(done: Boolean) {
        context.appForgeDataStore.edit { it[Keys.ONBOARDING_DONE] = done }
    }

    suspend fun setWorkerEndpointUrl(url: String): Result<String> {
        val validated = InputSanitizer.validateWorkerUrl(url)
        validated.onSuccess { cleanUrl ->
            context.appForgeDataStore.edit { prefs ->
                if (cleanUrl.isBlank()) {
                    prefs.remove(Keys.WORKER_URL_ENC)
                } else {
                    prefs[Keys.WORKER_URL_ENC] = KeystoreCrypto.encrypt(cleanUrl)
                }
            }
        }
        return validated
    }

    companion object {
        const val DEFAULT_SESSION_TTL_MS: Long = 24L * 60L * 60L * 1000L

        internal fun parseSessionToken(payload: String, nowMillis: Long = System.currentTimeMillis()): SessionToken? {
            val parts = payload.split("|")
            if (parts.size != 3) return null
            val uid = parts[0].trim()
            val version = parts[1].toLongOrNull() ?: return null
            val expiresAt = parts[2].toLongOrNull() ?: return null
            if (uid.isBlank() || version < 1L || nowMillis > expiresAt) return null
            return SessionToken(uid = uid, sessionVersion = version, expiresAt = expiresAt)
        }
    }
}
