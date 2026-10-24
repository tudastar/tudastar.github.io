package com.example.tudastar.logic.parent

import android.content.Context
import androidx.compose.runtime.mutableStateOf
import com.example.tudastar.logic.profile.ProfileStore
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

/**
 * Szülői beállítások: PIN kód (sózott SHA-256 hash-ként tárolva, sosem nyílt szövegként) és a gyermek neve.
 *
 * Elfelejtett PIN esetén a PIN beállításakor egyszer megmutatott helyreállító kóddal lehet új PIN-t
 * beállítani. Ha az is elveszett: Android Beállítások › Alkalmazások › Tudástár › Tárhely › Adatok törlése
 * (ez a haladást is törli).
 */
class ParentSettings(context: Context, private val profiles: ProfileStore) {

    companion object {
        const val PIN_LENGTH = 4
        const val MAX_ATTEMPTS = 5
        const val LOCKOUT_MILLIS = 60_000L
        const val RECOVERY_CODE_LENGTH = 8

        // Összetéveszthető karakterek (0/O, 1/I/L) nélkül
        private const val RECOVERY_ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"

        fun normalizeRecoveryCode(code: String): String = code.uppercase().filter { it.isLetterOrDigit() }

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

    fun hasRecoveryCode(): Boolean = prefs.contains("recovery_hash")

    /** Új helyreállító kód: csak a hash-e tárolódik, magát a kódot egyszer kell megmutatni a szülőnek. */
    fun createRecoveryCode(): String {
        val random = SecureRandom()
        val code = (1..RECOVERY_CODE_LENGTH).map { RECOVERY_ALPHABET[random.nextInt(RECOVERY_ALPHABET.length)] }.joinToString("")
        val salt = ByteArray(16).also { random.nextBytes(it) }
        prefs.edit()
            .putString("recovery_salt", Base64.getEncoder().encodeToString(salt))
            .putString("recovery_hash", hash(salt, code))
            .apply()
        return code.chunked(4).joinToString("-")
    }

    /** Helyreállító kód ellenőrzése, ugyanazzal a kizárással, mint a PIN-nél. */
    fun checkRecoveryCode(code: String): PinCheck {
        val now = System.currentTimeMillis()
        val lockedUntil = prefs.getLong("locked_until", 0L)
        if (lockedUntil > now) return PinCheck.LockedOut(((lockedUntil - now) / 1000).toInt() + 1)

        val salt = Base64.getDecoder().decode(prefs.getString("recovery_salt", "") ?: "")
        if (hasRecoveryCode() && hash(salt, normalizeRecoveryCode(code)) == prefs.getString("recovery_hash", null)) {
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

    private val _allTopicsFree = mutableStateOf(prefs.getBoolean("all_topics_free", false))

    /** A szülő minden témát ingyen feloldhat (nem kell hozzá csillag). Compose-ban megfigyelhető. */
    var allTopicsFree: Boolean
        get() = _allTopicsFree.value
        set(value) {
            _allTopicsFree.value = value
            prefs.edit().putBoolean("all_topics_free", value).apply()
        }

    /** Az aktív gyerekprofil neve (oklevél, köszöntés). */
    var childName: String
        get() = profiles.current().name
        set(value) = profiles.update(profiles.current().copy(name = value.trim()))
}
