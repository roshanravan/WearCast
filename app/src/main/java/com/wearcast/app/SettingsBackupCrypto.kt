package com.wearcast.app

import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import org.json.JSONObject

internal const val ENCRYPTED_SETTINGS_FORMAT = "wearcast-settings-encrypted"
internal const val MAX_SETTINGS_BACKUP_BYTES = 4 * 1024 * 1024
private const val ITERATIONS = 600_000
private val backupAad = "$ENCRYPTED_SETTINGS_FORMAT|1|PBKDF2-HMAC-SHA256|$ITERATIONS|AES-256-GCM".toByteArray(Charsets.UTF_8)

internal object SettingsBackupCrypto {
    private fun cipher(password: CharArray, salt: ByteArray, nonce: ByteArray, mode: Int): Cipher {
        require(password.size in 12..256)
        val spec = PBEKeySpec(password, salt, ITERATIONS, 256)
        val key = try { SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded }
        finally { spec.clearPassword() }
        return try {
            Cipher.getInstance("AES/GCM/NoPadding").apply {
                init(mode, SecretKeySpec(key, "AES"), GCMParameterSpec(128, nonce))
                updateAAD(backupAad)
            }
        } finally { key.fill(0) }
    }

    fun encrypt(payload: JSONObject, password: CharArray): JSONObject {
        val random = SecureRandom()
        val salt = ByteArray(16).also(random::nextBytes)
        val nonce = ByteArray(12).also(random::nextBytes)
        val plaintext = payload.toString().toByteArray(Charsets.UTF_8)
        val encoder = Base64.getEncoder()
        try {
            require(plaintext.size <= MAX_SETTINGS_BACKUP_BYTES / 2)
            val encrypted = cipher(password, salt, nonce, Cipher.ENCRYPT_MODE).doFinal(plaintext)
            return JSONObject().put("format", ENCRYPTED_SETTINGS_FORMAT).put("schema", 1)
                .put("kdf", "PBKDF2-HMAC-SHA256").put("iterations", ITERATIONS)
                .put("cipher", "AES-256-GCM").put("salt", encoder.encodeToString(salt))
                .put("nonce", encoder.encodeToString(nonce)).put("ciphertext", encoder.encodeToString(encrypted))
        } finally { plaintext.fill(0) }
    }

    fun decrypt(envelope: JSONObject, password: CharArray): JSONObject {
        require(envelope.keys().asSequence().toSet() == setOf("format", "schema", "kdf", "iterations", "cipher", "salt", "nonce", "ciphertext"))
        require(envelope.getString("format") == ENCRYPTED_SETTINGS_FORMAT && envelope.get("schema") == 1)
        require(envelope.getString("kdf") == "PBKDF2-HMAC-SHA256" && envelope.get("iterations") == ITERATIONS &&
            envelope.getString("cipher") == "AES-256-GCM")
        val decoder = Base64.getDecoder()
        val salt = decoder.decode(envelope.getString("salt"))
        val nonce = decoder.decode(envelope.getString("nonce"))
        val encoded = envelope.getString("ciphertext")
        require(salt.size == 16 && nonce.size == 12 && encoded.length <= MAX_SETTINGS_BACKUP_BYTES)
        val encrypted = decoder.decode(encoded)
        require(encrypted.size in 16..(MAX_SETTINGS_BACKUP_BYTES / 2 + 16))
        val plaintext = cipher(password, salt, nonce, Cipher.DECRYPT_MODE).doFinal(encrypted)
        return try { JSONObject(plaintext.toString(Charsets.UTF_8)) } finally { plaintext.fill(0) }
    }
}
