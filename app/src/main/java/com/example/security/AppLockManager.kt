package com.example.security

import android.content.Context
import android.content.SharedPreferences
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

class AppLockManager(
    private val prefs: SharedPreferences
) {
    constructor(context: Context) : this(
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    )

    fun isLockEnabled(): Boolean {
        return prefs.getBoolean(KEY_ENABLED, false) &&
            !prefs.getString(KEY_PIN_HASH, null).isNullOrBlank() &&
            !prefs.getString(KEY_PIN_SALT, null).isNullOrBlank()
    }

    fun isAutoLockOnBackground(): Boolean {
        return prefs.getBoolean(KEY_AUTO_LOCK_BG, true)
    }

    fun setAutoLockOnBackground(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_LOCK_BG, enabled).apply()
    }

    fun hasRecoveryCode(): Boolean {
        return !prefs.getString(KEY_RECOVERY_HASH, null).isNullOrBlank() &&
            !prefs.getString(KEY_RECOVERY_SALT, null).isNullOrBlank()
    }

    /**
     * Enables the 4-digit PIN lock and generates a fresh offline recovery code (e.g. CPF-4829-1735).
     * Returns the plaintext recovery code once so the user can write it down.
     */
    fun enableLockWithPin(pin: String): String {
        require(isValidPin(pin)) { "Kaody 4 isa ihany no ekena." }
        val pinSalt = randomSalt()
        val pinHash = hashSecret(pin, pinSalt)

        val recoveryCode = generateFormattedRecoveryCode()
        val recoverySalt = randomSalt()
        val recoveryHash = hashSecret(normalizeRecoveryCode(recoveryCode), recoverySalt)

        prefs.edit()
            .putBoolean(KEY_ENABLED, true)
            .putString(KEY_PIN_SALT, encodeHex(pinSalt))
            .putString(KEY_PIN_HASH, encodeHex(pinHash))
            .putString(KEY_RECOVERY_SALT, encodeHex(recoverySalt))
            .putString(KEY_RECOVERY_HASH, encodeHex(recoveryHash))
            .apply()

        return recoveryCode
    }

    fun changePin(newPin: String) {
        require(isValidPin(newPin)) { "Kaody 4 isa ihany no ekena." }
        val pinSalt = randomSalt()
        val pinHash = hashSecret(newPin, pinSalt)
        prefs.edit()
            .putBoolean(KEY_ENABLED, true)
            .putString(KEY_PIN_SALT, encodeHex(pinSalt))
            .putString(KEY_PIN_HASH, encodeHex(pinHash))
            .apply()
    }

    fun regenerateRecoveryCode(): String {
        val recoveryCode = generateFormattedRecoveryCode()
        val recoverySalt = randomSalt()
        val recoveryHash = hashSecret(normalizeRecoveryCode(recoveryCode), recoverySalt)
        prefs.edit()
            .putString(KEY_RECOVERY_SALT, encodeHex(recoverySalt))
            .putString(KEY_RECOVERY_HASH, encodeHex(recoveryHash))
            .apply()
        return recoveryCode
    }

    fun disableLock() {
        prefs.edit()
            .putBoolean(KEY_ENABLED, false)
            .remove(KEY_PIN_SALT)
            .remove(KEY_PIN_HASH)
            .remove(KEY_RECOVERY_SALT)
            .remove(KEY_RECOVERY_HASH)
            .apply()
    }

    fun verifyPin(pin: String): Boolean {
        if (!isLockEnabled() || !isValidPin(pin)) return false
        val saltHex = prefs.getString(KEY_PIN_SALT, null) ?: return false
        val hashHex = prefs.getString(KEY_PIN_HASH, null) ?: return false
        val salt = decodeHex(saltHex) ?: return false
        val expected = decodeHex(hashHex) ?: return false
        val actual = hashSecret(pin, salt)
        return MessageDigest.isEqual(actual, expected)
    }

    fun verifyRecoveryCode(input: String): Boolean {
        val normalized = normalizeRecoveryCode(input)
        if (normalized.length < 8) return false
        val saltHex = prefs.getString(KEY_RECOVERY_SALT, null) ?: return false
        val hashHex = prefs.getString(KEY_RECOVERY_HASH, null) ?: return false
        val salt = decodeHex(saltHex) ?: return false
        val expected = decodeHex(hashHex) ?: return false
        val actual = hashSecret(normalized, salt)
        return MessageDigest.isEqual(actual, expected)
    }

    companion object {
        const val PIN_LENGTH = 4
        private const val PREFS_NAME = "cash_point_security_prefs"
        private const val KEY_ENABLED = "lock_enabled"
        private const val KEY_AUTO_LOCK_BG = "auto_lock_background"
        private const val KEY_PIN_SALT = "pin_salt"
        private const val KEY_PIN_HASH = "pin_hash"
        private const val KEY_RECOVERY_SALT = "recovery_salt"
        private const val KEY_RECOVERY_HASH = "recovery_hash"
        private const val PBKDF2_ITERATIONS = 10_000
        private const val HASH_BITS = 256

        private val secureRandom = SecureRandom()

        fun isValidPin(pin: String): Boolean =
            pin.length == PIN_LENGTH && pin.all { it.isDigit() }

        fun normalizeRecoveryCode(raw: String): String {
            val cleaned = raw.uppercase().filter { it.isLetterOrDigit() }
            return if (cleaned.startsWith("CPF")) cleaned else "CPF$cleaned"
        }

        private fun generateFormattedRecoveryCode(): String {
            val part1 = (1000 + secureRandom.nextInt(9000)).toString()
            val part2 = (1000 + secureRandom.nextInt(9000)).toString()
            return "CPF-$part1-$part2"
        }

        private fun randomSalt(): ByteArray {
            val bytes = ByteArray(16)
            secureRandom.nextBytes(bytes)
            return bytes
        }

        private fun hashSecret(secret: String, salt: ByteArray): ByteArray {
            val spec = PBEKeySpec(secret.toCharArray(), salt, PBKDF2_ITERATIONS, HASH_BITS)
            return try {
                SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec)
                    .encoded
            } finally {
                spec.clearPassword()
            }
        }

        private fun encodeHex(bytes: ByteArray): String {
            val out = StringBuilder(bytes.size * 2)
            for (b in bytes) {
                val v = b.toInt() and 0xFF
                out.append("0123456789abcdef"[v ushr 4])
                out.append("0123456789abcdef"[v and 0x0F])
            }
            return out.toString()
        }

        private fun decodeHex(value: String): ByteArray? {
            if (value.length % 2 != 0) return null
            return try {
                ByteArray(value.length / 2) { idx ->
                    value.substring(idx * 2, idx * 2 + 2).toInt(16).toByte()
                }
            } catch (_: NumberFormatException) {
                null
            }
        }
    }
}
