package com.wearcast.app

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

internal fun validCredentialScope(scope: String): Boolean = scope in setOf(
    "openrouter", "gemini", "groq", "mistral", "claude", "grok", "openai", "together"
) || Regex("(?:custom|local)\\.[a-f0-9]{64}").matches(scope)

internal fun validBackupCredential(key: String) = key.length in 8..512 && key.all { it.code in 33..126 }
internal val backupSupportsCloud: Boolean get() = BuildConfig.DISTRIBUTION_CHANNEL != "F-Droid"

internal class WardrobeCloudKey(context: Context, private val scope: String = "openrouter") {
    internal val preferences = context.getSharedPreferences(
        if (scope == "openrouter") "wardrobeCloudCredential" else "wardrobeCloudCredential.$scope", Context.MODE_PRIVATE
    )
    private val alias = "wearcast.$scope.wardrobe"

    private fun store() = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
    private fun secret(): SecretKey {
        val existing = store().getKey(alias, null) as? SecretKey
        return existing ?: KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").run {
            init(KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
            generateKey()
        }
    }

    internal fun prepare(key: String): Map<String, String> {
        require(validCredentialScope(scope) && validBackupCredential(key))
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secret())
        val bytes = key.toByteArray(Charsets.UTF_8)
        val encrypted = try { Base64.encodeToString(cipher.doFinal(bytes), Base64.NO_WRAP) } finally { bytes.fill(0) }
        val nonce = Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
        return mapOf("cipher" to encrypted, "iv" to nonce)
    }

    fun save(key: String) {
        val prepared = prepare(key)
        check(preferences.edit().putString("cipher", prepared.getValue("cipher")).putString("iv", prepared.getValue("iv")).commit())
    }
    fun read(): String? = runCatching {
        val encrypted = preferences.getString("cipher", null) ?: return null
        val nonce = preferences.getString("iv", null) ?: return null
        val key = store().getKey(alias, null) as? SecretKey ?: return null
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, Base64.decode(nonce, Base64.NO_WRAP)))
        cipher.doFinal(Base64.decode(encrypted, Base64.NO_WRAP)).toString(Charsets.UTF_8)
    }.getOrNull()

    fun delete() {
        store().deleteEntry(alias)
        check(preferences.edit().clear().commit())
    }

    companion object {
        internal fun exportAll(context: Context): Map<String, String> {
            if (!backupSupportsCloud) return emptyMap()
            val aliases = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }.aliases()
            val storedScopes = java.io.File(context.applicationInfo.dataDir, "shared_prefs").list().orEmpty()
                .filter { it.startsWith("wardrobeCloudCredential.") && it.endsWith(".xml") }
                .map { it.removePrefix("wardrobeCloudCredential.").removeSuffix(".xml") }
            val aliasScopes = aliases.toList().filter { it.startsWith("wearcast.") && it.endsWith(".wardrobe") }
                .map { it.removePrefix("wearcast.").removeSuffix(".wardrobe") }
            return (storedScopes + aliasScopes + "openrouter").distinct().mapNotNull { scope ->
                if (!validCredentialScope(scope)) return@mapNotNull null
                val vault = WardrobeCloudKey(context, scope)
                if (!vault.preferences.contains("cipher")) return@mapNotNull null
                scope to requireNotNull(vault.read())
            }.toMap()
        }
    }
}
