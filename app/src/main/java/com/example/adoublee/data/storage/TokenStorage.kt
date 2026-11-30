package com.example.adoublee.data.storage

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

interface TokenStore {
    suspend fun getAccessToken(): String?
    suspend fun getRefreshToken(): String?
    suspend fun saveTokens(accessToken: String, refreshToken: String)
    suspend fun clearTokens()
}

private val Context.tokenDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "adoublee_secure_tokens"
)

/**
 * Menyimpan access_token dan refresh_token dalam DataStore Preferences
 * setelah dienkripsi dengan Android Keystore AES-GCM.
 */
class EncryptedTokenStorage(
    private val context: Context,
    private val cryptoManager: CryptoManager = CryptoManager()
) : TokenStore {

    override suspend fun getAccessToken(): String? {
        val encrypted = context.tokenDataStore.data.first()[KEY_ACCESS_TOKEN] ?: return null
        return cryptoManager.decrypt(encrypted)
    }

    override suspend fun getRefreshToken(): String? {
        val encrypted = context.tokenDataStore.data.first()[KEY_REFRESH_TOKEN] ?: return null
        return cryptoManager.decrypt(encrypted)
    }

    override suspend fun saveTokens(accessToken: String, refreshToken: String) {
        val encryptedAccess = cryptoManager.encrypt(accessToken)
        val encryptedRefresh = cryptoManager.encrypt(refreshToken)
        context.tokenDataStore.edit { prefs ->
            prefs[KEY_ACCESS_TOKEN] = encryptedAccess
            prefs[KEY_REFRESH_TOKEN] = encryptedRefresh
        }
    }

    override suspend fun clearTokens() {
        context.tokenDataStore.edit { prefs ->
            prefs.remove(KEY_ACCESS_TOKEN)
            prefs.remove(KEY_REFRESH_TOKEN)
        }
    }

    companion object {
        private val KEY_ACCESS_TOKEN = stringPreferencesKey("access_token_enc")
        private val KEY_REFRESH_TOKEN = stringPreferencesKey("refresh_token_enc")
    }
}
