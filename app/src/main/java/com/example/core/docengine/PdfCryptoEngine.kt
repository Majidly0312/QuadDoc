package com.example.core.docengine

import android.util.Base64
import java.io.File
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Lightweight real AES-256-GCM local encryption engine (no external crypto JARs).
 * File layout: [4 bytes magic "QDENC"][16 bytes salt][12 bytes IV][ciphertext+tag]
 */
object PdfCryptoEngine {
    private val MAGIC = byteArrayOf('Q'.code.toByte(), 'D'.code.toByte(), 'E'.code.toByte(), 'N'.code.toByte())
    private const val SALT_LEN = 16
    private const val IV_LEN = 12
    private const val ITERATIONS = 10_000
    private const val KEY_BITS = 256
    private const val MAX_CRYPTO_BYTES = 64L * 1024 * 1024 // GCM keeps the whole file in RAM

    fun isEncryptedFile(file: File): Boolean {
        if (!file.exists() || file.length() < MAGIC.size + SALT_LEN + IV_LEN) return false
        return try {
            val head = ByteArray(MAGIC.size)
            file.inputStream().use { it.read(head) }
            head.contentEquals(MAGIC)
        } catch (_: Exception) {
            false
        }
    }

    fun encryptFile(source: File, destination: File, password: String) {
        require(password.isNotEmpty()) { "Parol boş ola bilməz" }
        require(source.length() in 1..MAX_CRYPTO_BYTES) { "Fayl şifrələmək üçün çox böyükdür" }
        val plain = source.readBytes()
        val random = SecureRandom()
        val salt = ByteArray(SALT_LEN).also(random::nextBytes)
        val iv = ByteArray(IV_LEN).also(random::nextBytes)
        val key = deriveKey(password, salt)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        val encrypted = cipher.doFinal(plain)

        destination.parentFile?.mkdirs()
        destination.outputStream().use { out ->
            out.write(MAGIC)
            out.write(salt)
            out.write(iv)
            out.write(encrypted)
        }
    }

    fun decryptToFile(encryptedFile: File, targetFile: File, password: String): Boolean {
        return try {
            if (encryptedFile.length() !in 1..MAX_CRYPTO_BYTES) return false
            val all = encryptedFile.readBytes()
            val headerSize = MAGIC.size + SALT_LEN + IV_LEN
            if (all.size <= headerSize) return false
            val magic = all.copyOfRange(0, MAGIC.size)
            if (!magic.contentEquals(MAGIC)) return false

            val salt = all.copyOfRange(MAGIC.size, MAGIC.size + SALT_LEN)
            val iv = all.copyOfRange(MAGIC.size + SALT_LEN, headerSize)
            val cipherBytes = all.copyOfRange(headerSize, all.size)

            val key = deriveKey(password, salt)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
            val plain = cipher.doFinal(cipherBytes)

            targetFile.parentFile?.mkdirs()
            targetFile.writeBytes(plain)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun passwordHash(password: String): String {
        val salt = "quaddoc_local_v2".toByteArray(Charsets.UTF_8)
        return Base64.encodeToString(deriveKey(password, salt).encoded, Base64.NO_WRAP)
    }

    private fun deriveKey(password: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val bytes = factory.generateSecret(spec).encoded
        return SecretKeySpec(bytes, "AES")
    }
}
