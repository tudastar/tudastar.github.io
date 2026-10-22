package com.example.tudastar.logic.parent

import android.content.Context
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

/**
 * Szülői beállítások: PIN kód (sózott SHA-256 hash-ként tárolva, sosem nyílt szövegként) és a gyermek neve.
 *
 * Elfelejtett PIN esetén: Android Beállítások › Alkalmazások › Tudástár › Tárhely › Adatok törlése
 * (ez a haladást is törli).
 */
class ParentSettings(context: Context) {

    companion object {
        const val PIN_LENGTH = 4
        const val MAX_ATTEMPTS = 5
        const val LOCKOUT_MILLIS = 60_000L

        fun isValidPin(pin: String): Boolean = pin.length == PIN_LENGTH && pin.all { it.isDigit() }

        internal fun hash(salt: ByteArray, pin: String): String {
            val digest = MessageDigest.getInstance("SHA-256")
            digest.update(salt)
            digest.update(pin.toByteArray(Charsets.UTF_8))
            return Base64.getEncoder().encodeToString(digest.digest())
        }
    }

    sealed interface PinCheck {
        data object Ok : PinCheck
        data class Wrong(val attemptsLeft: Int) : PinCheck
        data class LockedOut(val secondsLeft: Int) : PinCheck
    }

    private val prefs = context.getSharedPreferences("tudastar_parent", Context.MODE_PRIVATE)

    fun hasPin(): Boolean = prefs.contains("pin_hash")

    fun setPin(pin: String) {
        require(isValidPin(pin)) { "A PIN 4 számjegyből áll" }
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        prefs.edit()
            .putString("pin_salt", Base64.getEncoder().encodeToString(salt))
            .putString("pin_hash", hash(salt, pin))
            .putInt("failed_attempts", 0)
            .remove("locked_until")
            .apply()
    }

    fun checkPin(pin: String): PinCheck {
        val now = System.currentTimeMillis()
        val lockedUntil = prefs.getLong("locked_until", 0L)
        if (lockedUntil > now) {
            return PinCheck.LockedOut(((lockedUntil - now) / 1000).toInt() + 1)
        }

        val salt = Base64.getDecoder().decode(prefs.getString("pin_salt", "") ?: "")
        if (hash(salt, pin) == prefs.getString("pin_hash", null)) {
            prefs.edit().putInt("failed_attempts", 0).remove("locked_until").apply()
            return PinCheck.Ok
        }

        val failed = prefs.getInt("failed_attempts", 0) + 1
        return if (failed >= MAX_ATTEMPTS) {
            prefs.edit().putInt("failed_attempts", 0).putLong("locked_until", now + LOCKOUT_MILLIS).apply()
            PinCheck.LockedOut((LOCKOUT_MILLIS / 1000).toInt())
        } else {
            prefs.edit().putInt("failed_attempts", failed).apply()
            PinCheck.Wrong(MAX_ATTEMPTS - failed)
        }
    }

    var childName: String
        get() = prefs.getString("child_name", "") ?: ""
        set(value) = prefs.edit().putString("child_name", value.trim()).apply()
}
