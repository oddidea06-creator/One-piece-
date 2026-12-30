
package com.onepiece.ai

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object ApiKeyStorage {

    private const val PREFS_NAME = "one_piece_secure_settings"
    private const val KEY_NAME = "one_piece_gemini_key"
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"

    private fun getSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE)
        keyStore.load(null)

        val existingKey = keyStore.getKey(KEY_NAME, null) as? SecretKey

        if (existingKey != null) return existingKey

        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEYSTORE
        )

        val spec = KeyGenParameterSpec.Builder(
            KEY_NAME,
            KeyProperties.PURPOSE_ENCRYPT or
                KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true)
            .build()

        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    fun saveApiKey(context: Context, apiKey: String) {
        val cleanKey = apiKey.trim()

        if (cleanKey.isBlank()) {
            deleteApiKey(context)
            return
        }

        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getSecretKey())

        val encryptedBytes = cipher.doFinal(
            cleanKey.toByteArray(Charsets.UTF_8)
        )

        val combined = cipher.iv + encryptedBytes
        val encoded = Base64.encodeToString(
            combined,
            Base64.NO_WRAP
        )

        val saved = context.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        ).edit()
            .putString(KEY_NAME, encoded)
            .commit()

        if (!saved) {
            throw IllegalStateException("Unable to save API key securely.")
        }
    }

    fun getApiKey(context: Context): String {
        val preferences = context.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        )

        val encoded = preferences.getString(KEY_NAME, null)
            ?: return ""

        return try {
            val combined = Base64.decode(encoded, Base64.NO_WRAP)

            if (combined.size <= 12) {
                throw IllegalArgumentException("Invalid encrypted key.")
            }

            val iv = combined.copyOfRange(0, 12)
            val encryptedBytes = combined.copyOfRange(12, combined.size)

            val cipher = Cipher.getInstance(TRANSFORMATION)

            cipher.init(
                Cipher.DECRYPT_MODE,
                getSecretKey(),
                GCMParameterSpec(128, iv)
            )

            String(
                cipher.doFinal(encryptedBytes),
                Charsets.UTF_8
            )

        } catch (_: Exception) {
            deleteApiKey(context)
            ""
        }
    }

    fun deleteApiKey(context: Context) {
        context.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        ).edit()
            .remove(KEY_NAME)
            .commit()
    }
}
