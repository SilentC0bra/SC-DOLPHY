package com.droid.dolphy.ai

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Per-provider API keys, encrypted with an AES-256 key held in the Android
 * keystore. The key material never leaves the device and is never written to
 * the repo, to logs, or to any message.
 */
object AiKeyStore {
    private const val PREFS = "ai_plugin_generator"
    private const val KEY_ALIAS = "sc_dolphy_ai_generator"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val IV_BYTES = 12
    private const val TAG_BITS = 128

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun secretKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return generator.generateKey()
    }

    fun save(context: Context, providerId: String, apiKey: String) {
        val trimmed = apiKey.trim()
        if (trimmed.isEmpty()) {
            clear(context, providerId)
            return
        }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val encrypted = cipher.doFinal(trimmed.toByteArray(Charsets.UTF_8))
        val payload = Base64.encodeToString(cipher.iv, Base64.NO_WRAP) + ":" +
            Base64.encodeToString(encrypted, Base64.NO_WRAP)
        prefs(context).edit().putString("key_$providerId", payload).apply()
    }

    fun load(context: Context, providerId: String): String? {
        val payload = prefs(context).getString("key_$providerId", null) ?: return null
        return runCatching {
            val parts = payload.split(":")
            if (parts.size != 2) return@runCatching null
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val data = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(TAG_BITS, iv))
            String(cipher.doFinal(data), Charsets.UTF_8)
        }.getOrNull()
    }

    fun has(context: Context, providerId: String): Boolean = !load(context, providerId).isNullOrBlank()

    fun clear(context: Context, providerId: String) {
        prefs(context).edit().remove("key_$providerId").apply()
    }

    fun selectedProvider(context: Context): String =
        prefs(context).getString("provider", null) ?: AiProviders.all.first().id

    fun setSelectedProvider(context: Context, providerId: String) {
        prefs(context).edit().putString("provider", providerId).apply()
    }

    fun model(context: Context, providerId: String): String {
        val provider = AiProviders.byId(providerId)
        return prefs(context).getString("model_$providerId", null) ?: provider.defaultModel
    }

    fun setModel(context: Context, providerId: String, model: String) {
        prefs(context).edit().putString("model_$providerId", model.trim()).apply()
    }
}
