package com.example.data.security

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object PasswordHasher {
    private const val ITERATIONS = 100_000
    private const val KEY_LENGTH_BITS = 256
    private val random = SecureRandom()

    private const val BASE64_STD = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
    private const val BASE64_URL = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"

    fun generateSalt(): String {
        val bytes = ByteArray(16)
        random.nextBytes(bytes)
        return encodeBase64(bytes, urlSafe = false)
    }

    fun generateSessionId(): String {
        val bytes = ByteArray(24)
        random.nextBytes(bytes)
        return encodeBase64(bytes, urlSafe = true)
    }

    fun generateVerificationCode(): String {
        val value = 100000 + random.nextInt(900000)
        return value.toString()
    }

    fun hashPassword(password: String, saltBase64: String): String {
        val salt = decodeBase64(saltBase64)
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
        return try {
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            val hash = factory.generateSecret(spec).encoded
            encodeBase64(hash, urlSafe = false)
        } finally {
            spec.clearPassword()
        }
    }

    fun verifyPassword(password: String, saltBase64: String, expectedHashBase64: String): Boolean {
        val actual = decodeBase64(hashPassword(password, saltBase64))
        val expected = decodeBase64(expectedHashBase64)
        return actual.isNotEmpty() && expected.isNotEmpty() && MessageDigest.isEqual(actual, expected)
    }

    fun hashVerificationCode(code: String, saltBase64: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(decodeBase64(saltBase64))
        val hashed = digest.digest(code.trim().toByteArray(Charsets.UTF_8))
        return encodeBase64(hashed, urlSafe = false)
    }

    fun verifyCodeHash(code: String, saltBase64: String, expectedHashBase64: String): Boolean {
        if (expectedHashBase64.isBlank()) return false
        val actual = decodeBase64(hashVerificationCode(code, saltBase64))
        val expected = decodeBase64(expectedHashBase64)
        return actual.isNotEmpty() && expected.isNotEmpty() && MessageDigest.isEqual(actual, expected)
    }

    internal fun encodeBase64(bytes: ByteArray, urlSafe: Boolean): String {
        val alphabet = if (urlSafe) BASE64_URL else BASE64_STD
        val out = StringBuilder((bytes.size + 2) / 3 * 4)
        var i = 0
        while (i < bytes.size) {
            val b0 = bytes[i].toInt() and 0xFF
            val b1 = if (i + 1 < bytes.size) bytes[i + 1].toInt() and 0xFF else -1
            val b2 = if (i + 2 < bytes.size) bytes[i + 2].toInt() and 0xFF else -1

            out.append(alphabet[b0 ushr 2])
            out.append(alphabet[((b0 and 0x03) shl 4) or (if (b1 >= 0) (b1 ushr 4) else 0)])
            if (b1 >= 0) {
                out.append(alphabet[((b1 and 0x0F) shl 2) or (if (b2 >= 0) (b2 ushr 6) else 0)])
            } else if (!urlSafe) {
                out.append('=')
            }
            if (b2 >= 0) {
                out.append(alphabet[b2 and 0x3F])
            } else if (!urlSafe) {
                out.append('=')
            }
            i += 3
        }
        return out.toString()
    }

    internal fun decodeBase64(input: String): ByteArray {
        val clean = input.trim().trimEnd('=')
        if (clean.isEmpty()) return ByteArray(0)
        val out = ArrayList<Byte>(clean.length * 3 / 4)
        var buffer = 0
        var bitsCollected = 0
        for (ch in clean) {
            val val6 = when (ch) {
                in 'A'..'Z' -> ch - 'A'
                in 'a'..'z' -> ch - 'a' + 26
                in '0'..'9' -> ch - '0' + 52
                '+', '-' -> 62
                '/', '_' -> 63
                else -> continue
            }
            buffer = (buffer shl 6) or val6
            bitsCollected += 6
            if (bitsCollected >= 8) {
                bitsCollected -= 8
                out.add(((buffer ushr bitsCollected) and 0xFF).toByte())
            }
        }
        return out.toByteArray()
    }
}
