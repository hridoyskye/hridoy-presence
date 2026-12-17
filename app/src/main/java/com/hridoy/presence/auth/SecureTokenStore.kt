package com.hridoy.presence.auth

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import org.json.JSONObject
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private val Context.authDataStore by preferencesDataStore(name = "encrypted_auth")

data class StoredAuth(
    val accessToken: String,
    val refreshToken: String,
    val expiresAtMillis: Long,
    val pendingState: String = "",
    val pendingVerifier: String = ""
)

class SecureTokenStore(private val context: Context) {
    private val payloadKey = stringPreferencesKey("encrypted_payload")

    suspend fun read(): StoredAuth? {
        val encoded = context.authDataStore.data.first()[payloadKey] ?: return null
        return try {
            val packed = Base64.decode(encoded, Base64.NO_WRAP)
            val iv = packed.copyOfRange(0, 12)
            val encrypted = packed.copyOfRange(12, packed.size)
            val json = JSONObject(decrypt(iv, encrypted).decodeToString())
            StoredAuth(
                json.optString("access"),
                json.optString("refresh"),
                json.optLong("expires"),
                json.optString("state"),
                json.optString("verifier")
            )
        } catch (failure: Exception) {
            throw IllegalStateException(
                "Saved Discord credentials could not be decrypted. Disconnect and connect again.",
                failure
            )
        }
    }

    suspend fun write(auth: StoredAuth) {
        val json = JSONObject()
            .put("access", auth.accessToken)
            .put("refresh", auth.refreshToken)
            .put("expires", auth.expiresAtMillis)
            .put("state", auth.pendingState)
            .put("verifier", auth.pendingVerifier)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val encrypted = cipher.doFinal(json.toString().toByteArray())
        val packed = cipher.iv + encrypted
        context.authDataStore.edit { it[payloadKey] = Base64.encodeToString(packed, Base64.NO_WRAP) }
    }

    suspend fun clear() {
        context.authDataStore.edit { it.remove(payloadKey) }
    }

    private fun decrypt(iv: ByteArray, encrypted: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, iv))
        return cipher.doFinal(encrypted)
    }

    private fun secretKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").run {
            init(
                KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setRandomizedEncryptionRequired(true)
                    .build()
            )
            generateKey()
        }
    }

    private companion object {
        const val KEY_ALIAS = "hridoy_presence_oauth_key"
    }
}
