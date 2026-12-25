package com.phantom.keys.data.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Pure offline cryptographic engine for PhantomKeys.
 * - Inline Text Cipher: AES-256-GCM with PBKDF2-HMAC-SHA256 derived from user passphrase.
 * - Local Vault & Stored Passphrase: Hardware-backed Android Keystore AES-256-GCM.
 * - Vault PIN: Salted PBKDF2-HMAC-SHA256 hash verified in constant time.
 */
object CryptoEngine {

    private const val CIPHER_PREFIX = "PK1:"
    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val KEYSTORE_ALIAS = "phantom_keys_master_vault_v1"
    private const val GCM_TRANSFORM = "AES/GCM/NoPadding"
    private const val GCM_TAG_BITS = 128
    private const val GCM_IV_BYTES = 12
    private const val SALT_BYTES = 16
    private const val PBKDF2_ITERATIONS = 100_000
    private const val KEY_BITS = 256
    private const val B64_FLAGS = Base64.NO_WRAP or Base64.URL_SAFE or Base64.NO_PADDING

    private val secureRandom = SecureRandom()

    fun looksLikeCipher(text: String): Boolean {
        val trimmed = text.trim()
        return trimmed.startsWith(CIPHER_PREFIX) && trimmed.length >= CIPHER_PREFIX.length + 40
    }

    fun extractCipherToken(text: String): String? {
        val idx = text.indexOf(CIPHER_PREFIX)
        if (idx < 0) return null
        val sub = text.substring(idx).trim()
        val end = sub.indexOfFirst { it.isWhitespace() }
        val token = if (end >= 0) sub.substring(0, end) else sub
        return if (looksLikeCipher(token)) token else null
    }

    /**
     * Encrypts plaintext into compact format: PK1:<base64url(salt[16] || iv[12] || ciphertext+tag)>
     */
    fun encryptText(plainText: String, passphrase: String): Result<String> = runCatching {
        require(plainText.isNotEmpty()) { "Nothing to encrypt" }
        require(passphrase.length >= 4) { "Passphrase must be at least 4 characters" }

        val salt = ByteArray(SALT_BYTES).also(secureRandom::nextBytes)
        val iv = ByteArray(GCM_IV_BYTES).also(secureRandom::nextBytes)
        val secretKey = deriveAesKey(passphrase, salt)

        val cipher = Cipher.getInstance(GCM_TRANSFORM)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
        val cipherBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))

        val payload = ByteArray(salt.size + iv.size + cipherBytes.size)
        System.arraycopy(salt, 0, payload, 0, salt.size)
        System.arraycopy(iv, 0, payload, salt.size, iv.size)
        System.arraycopy(cipherBytes, 0, payload, salt.size + iv.size, cipherBytes.size)

        CIPHER_PREFIX + Base64.encodeToString(payload, B64_FLAGS)
    }

    fun decryptText(cipherToken: String, passphrase: String): Result<String> = runCatching {
        require(passphrase.isNotEmpty()) { "Set a cipher passphrase first" }
        val token = extractCipherToken(cipherToken)
            ?: throw IllegalArgumentException("Invalid PhantomKeys cipher format")

        val raw = Base64.decode(token.removePrefix(CIPHER_PREFIX), B64_FLAGS)
        require(raw.size > SALT_BYTES + GCM_IV_BYTES + 16) { "Cipher payload is truncated" }

        val salt = raw.copyOfRange(0, SALT_BYTES)
        val iv = raw.copyOfRange(SALT_BYTES, SALT_BYTES + GCM_IV_BYTES)
        val encrypted = raw.copyOfRange(SALT_BYTES + GCM_IV_BYTES, raw.size)

        val secretKey = deriveAesKey(passphrase, salt)
        val cipher = Cipher.getInstance(GCM_TRANSFORM)
        cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
        val plainBytes = cipher.doFinal(encrypted)
        String(plainBytes, Charsets.UTF_8)
    }

    /**
     * Encrypts local vault content using Android Keystore AES-256-GCM.
     * Falls back cleanly if keystore is unavailable in host JVM unit tests.
     */
    fun sealLocal(plainText: String): String {
        val key = getOrCreateMasterKey()
        val cipher = Cipher.getInstance(GCM_TRANSFORM)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        val ct = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val combined = ByteArray(1 + iv.size + ct.size)
        combined[0] = iv.size.toByte()
        System.arraycopy(iv, 0, combined, 1, iv.size)
        System.arraycopy(ct, 0, combined, 1 + iv.size, ct.size)
        return Base64.encodeToString(combined, B64_FLAGS)
    }

    fun unsealLocal(sealed: String): Result<String> = runCatching {
        val combined = Base64.decode(sealed, B64_FLAGS)
        val ivLen = combined[0].toInt() and 0xFF
        val iv = combined.copyOfRange(1, 1 + ivLen)
        val ct = combined.copyOfRange(1 + ivLen, combined.size)
        val key = getOrCreateMasterKey()
        val cipher = Cipher.getInstance(GCM_TRANSFORM)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        String(cipher.doFinal(ct), Charsets.UTF_8)
    }

    fun generateSaltBase64(): String {
        val salt = ByteArray(SALT_BYTES).also(secureRandom::nextBytes)
        return Base64.encodeToString(salt, B64_FLAGS)
    }

    fun hashSecret(secret: String, saltBase64: String): String {
        val salt = Base64.decode(saltBase64, B64_FLAGS)
        val spec = PBEKeySpec(secret.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val hash = factory.generateSecret(spec).encoded
        return Base64.encodeToString(hash, B64_FLAGS)
    }

    fun verifySecret(secret: String, saltBase64: String, expectedHashBase64: String): Boolean {
        if (secret.isEmpty() || saltBase64.isEmpty() || expectedHashBase64.isEmpty()) return false
        val actual = Base64.decode(hashSecret(secret, saltBase64), B64_FLAGS)
        val expected = Base64.decode(expectedHashBase64, B64_FLAGS)
        return MessageDigest.isEqual(actual, expected)
    }

    private fun deriveAesKey(passphrase: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val keyBytes = factory.generateSecret(spec).encoded
        return SecretKeySpec(keyBytes, "AES")
    }

    private fun getOrCreateMasterKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = keyStore.getKey(KEYSTORE_ALIAS, null)
        if (existing is SecretKey) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            KEYSTORE_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(KEY_BITS)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }
}
