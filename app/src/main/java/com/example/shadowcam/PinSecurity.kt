package com.example.shadowcam

import android.content.SharedPreferences
import android.util.Base64
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** Stores only a salted, iterated PIN hash; the PIN itself is never persisted. */
object PinSecurity {
    private const val KEY_SALT = "app_pin_salt"
    private const val KEY_HASH = "app_pin_hash"
    private const val ITERATIONS = 120_000
    private const val KEY_BITS = 256

    fun hasPin(preferences: SharedPreferences): Boolean =
        !preferences.getString(KEY_SALT, null).isNullOrBlank() &&
            !preferences.getString(KEY_HASH, null).isNullOrBlank()

    fun savePin(preferences: SharedPreferences, pin: String) {
        val salt = ByteArray(16)
        SecureRandom().nextBytes(salt)
        val hash = derive(pin, salt)
        preferences.edit()
            .putString(KEY_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString(KEY_HASH, Base64.encodeToString(hash, Base64.NO_WRAP))
            .apply()
    }

    fun verifyPin(preferences: SharedPreferences, pin: String): Boolean {
        val saltText = preferences.getString(KEY_SALT, null) ?: return false
        val hashText = preferences.getString(KEY_HASH, null) ?: return false
        return try {
            val salt = Base64.decode(saltText, Base64.NO_WRAP)
            val expected = Base64.decode(hashText, Base64.NO_WRAP)
            val actual = derive(pin, salt)
            java.security.MessageDigest.isEqual(expected, actual)
        } catch (_: IllegalArgumentException) {
            false
        }
    }

    private fun derive(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, KEY_BITS)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}
