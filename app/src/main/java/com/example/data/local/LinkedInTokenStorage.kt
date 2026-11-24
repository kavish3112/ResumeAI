package com.example.data.local

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.core.content.edit
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.example.data.model.LinkedInAuthState

private const val TAG = "LinkedInTokenStorage"

/**
 * Encrypted storage for LinkedIn OAuth 2.0 tokens, PKCE verifiers, and CSRF state
 * powered by [EncryptedSharedPreferences] and [MasterKey] (`androidx.security:security-crypto-ktx`).
 */
class LinkedInTokenStorage(context: Context) {

    private val appContext = context.applicationContext

    private val prefs: SharedPreferences by lazy {
        createEncryptedPrefs() ?: appContext.getSharedPreferences(FALLBACK_PREFS_NAME, Context.MODE_PRIVATE)
    }

    @Suppress("DEPRECATION")
    private fun createEncryptedPrefs(): SharedPreferences? = runCatching {
        val masterKey = MasterKey.Builder(appContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        EncryptedSharedPreferences.create(
            appContext,
            ENCRYPTED_PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }.onFailure { err ->
        Log.w(TAG, "EncryptedSharedPreferences unavailable in current runtime (${err.message}); using private SharedPreferences fallback.")
    }.getOrNull()

    fun savePendingOAuthRequest(csrfState: String, codeVerifier: String) {
        prefs.edit {
            putString(KEY_PENDING_STATE, csrfState)
            putString(KEY_CODE_VERIFIER, codeVerifier)
        }
    }

    fun getPendingCsrfState(): String = prefs.getString(KEY_PENDING_STATE, "").orEmpty()

    fun getPendingCodeVerifier(): String = prefs.getString(KEY_CODE_VERIFIER, "").orEmpty()

    fun clearPendingOAuthRequest() {
        prefs.edit {
            remove(KEY_PENDING_STATE)
            remove(KEY_CODE_VERIFIER)
        }
    }

    fun saveSession(authState: LinkedInAuthState) {
        prefs.edit {
            putBoolean(KEY_IS_CONNECTED, authState.isConnected)
            putString(KEY_ACCESS_TOKEN, authState.accessToken)
            putLong(KEY_EXPIRES_AT, authState.expiresAtMillis)
            putString(KEY_MEMBER_SUB, authState.memberSub)
            putString(KEY_FULL_NAME, authState.fullName)
            putString(KEY_EMAIL, authState.email)
            putString(KEY_PICTURE_URL, authState.pictureUrl)
            putString(KEY_LOCALE, authState.locale)
        }
    }

    fun loadSession(): LinkedInAuthState? {
        val isConnected = prefs.getBoolean(KEY_IS_CONNECTED, false)
        val token = prefs.getString(KEY_ACCESS_TOKEN, "").orEmpty()
        val expiresAt = prefs.getLong(KEY_EXPIRES_AT, 0L)
        if (!isConnected || token.isBlank()) return null
        if (expiresAt > 0L && System.currentTimeMillis() >= expiresAt) {
            clearAll()
            return null
        }

        val fullName = prefs.getString(KEY_FULL_NAME, "").orEmpty()
        return LinkedInAuthState(
            isConnected = true,
            isAuthenticating = false,
            accessToken = token,
            expiresAtMillis = expiresAt,
            memberSub = prefs.getString(KEY_MEMBER_SUB, "").orEmpty(),
            fullName = fullName,
            email = prefs.getString(KEY_EMAIL, "").orEmpty(),
            pictureUrl = prefs.getString(KEY_PICTURE_URL, "").orEmpty(),
            locale = prefs.getString(KEY_LOCALE, "").orEmpty(),
            statusMessage = "Authenticated via LinkedIn OAuth 2.0 (${fullName.ifBlank { "Member" }})"
        )
    }

    fun clearAll() {
        prefs.edit { clear() }
    }

    companion object {
        private const val ENCRYPTED_PREFS_NAME = "linkedin_oauth_encrypted_prefs"
        private const val FALLBACK_PREFS_NAME = "resumeai_linkedin_oauth_prefs"
        private const val KEY_PENDING_STATE = "csrf_state"
        private const val KEY_CODE_VERIFIER = "code_verifier"
        private const val KEY_IS_CONNECTED = "is_connected"
        private const val KEY_ACCESS_TOKEN = "access_token"
        private const val KEY_EXPIRES_AT = "expires_at"
        private const val KEY_MEMBER_SUB = "member_sub"
        private const val KEY_FULL_NAME = "full_name"
        private const val KEY_EMAIL = "email"
        private const val KEY_PICTURE_URL = "picture_url"
        private const val KEY_LOCALE = "locale"
    }
}
