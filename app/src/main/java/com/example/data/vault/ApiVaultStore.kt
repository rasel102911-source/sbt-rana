package com.example.data.vault

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.apiVaultDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "riya_api_vault",
)

data class VaultSecretMeta(
    val alias: String,
    val maskedPreview: String,
)

/**
 * Local AndroidKeyStore AES-256-GCM encrypted vault for optional user-supplied
 * external tool secrets. Never exposes plaintext values in lists after saving.
 */
@Singleton
class ApiVaultStore @Inject constructor(
    @ApplicationContext private val context: Context,
    private val cryptoHelper: KeystoreCryptoHelper,
) {
    val storedSecretMeta: Flow<List<VaultSecretMeta>> = context.apiVaultDataStore.data.map { prefs ->
        prefs.asMap().entries
            .filter { it.key.name.startsWith(KEY_PREFIX) }
            .map { (key, rawValue) ->
                val alias = key.name.removePrefix(KEY_PREFIX)
                val decrypted = cryptoHelper.decrypt(rawValue.toString())
                val suffix = if (decrypted.length > 4) decrypted.takeLast(4) else "••"
                VaultSecretMeta(alias = alias, maskedPreview = "••••••••$suffix")
            }
            .sortedBy { it.alias }
    }

    suspend fun saveSecret(alias: String, secretValue: String) {
        val cleanAlias = alias.trim().uppercase().replace(Regex("[^A-Z0-9_]"), "_")
        if (cleanAlias.isEmpty() || secretValue.isBlank()) return
        val encrypted = cryptoHelper.encrypt(secretValue.trim())
        context.apiVaultDataStore.edit { prefs ->
            prefs[stringPreferencesKey("$KEY_PREFIX$cleanAlias")] = encrypted
        }
    }

    suspend fun deleteSecret(alias: String) {
        context.apiVaultDataStore.edit { prefs ->
            prefs.remove(stringPreferencesKey("$KEY_PREFIX$alias"))
        }
    }

    private companion object {
        const val KEY_PREFIX = "secret_"
    }
}
