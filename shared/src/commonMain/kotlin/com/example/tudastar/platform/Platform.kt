package com.example.tudastar.platform

import com.example.tudastar.data.local.TudastarStore
import com.example.tudastar.notifications.QuestReminderScheduler
import com.example.tudastar.ui.util.KaraokeTtsManager
import kotlinx.coroutines.CoroutineDispatcher

/**
 * Kulcs–érték tároló a SharedPreferences mintájára (Androidon SharedPreferences, böngészőben localStorage).
 * Az API szándékosan ugyanaz, hogy a logikai kód változatlan maradhasson.
 */
interface Prefs {
    fun getString(key: String, defValue: String?): String?
    fun getInt(key: String, defValue: Int): Int
    fun getLong(key: String, defValue: Long): Long
    fun getFloat(key: String, defValue: Float): Float
    fun getBoolean(key: String, defValue: Boolean): Boolean
    fun getStringSet(key: String, defValues: Set<String>?): Set<String>?
    fun contains(key: String): Boolean

    /** Az összes érték (Boolean, Int, Long, Float, String vagy Set<String>) – mentéshez. */
    val all: Map<String, Any?>

    fun edit(): Editor

    interface Editor {
        fun putString(key: String, value: String?): Editor
        fun putInt(key: String, value: Int): Editor
        fun putLong(key: String, value: Long): Editor
        fun putFloat(key: String, value: Float): Editor
        fun putBoolean(key: String, value: Boolean): Editor
        fun putStringSet(key: String, values: Set<String>?): Editor
        fun remove(key: String): Editor
        fun clear(): Editor
        fun apply()
        fun commit(): Boolean
    }
}

/** A hangeffektek lejátszója (Androidon SoundPool, böngészőben Web Audio). */
interface SoundPlayer {
    fun play(sound: Sound, volume: Float)
}

enum class Sound(val fileName: String) {
    CLICK("sfx_click.wav"),
    SUCCESS("sfx_success.wav"),
    ERROR("sfx_error.wav"),
    FANFARE("sfx_fanfare.wav")
}

/**
 * A futtató környezet szolgáltatásai. Androidon a TudastarApplication, böngészőben a webes belépési pont adja.
 * A közös kód (logika, felület) csak ezen keresztül éri el a platformot.
 */
interface Platform {
    /** Böngészőben fut-e (a webes változatban néhány Android-funkció, pl. az értesítés, nem érhető el). */
    val isWeb: Boolean

    fun prefs(name: String): Prefs
    fun deletePrefs(name: String)

    /** Profilonként egy adattár (tananyag + haladás). */
    fun store(dbName: String): TudastarStore
    fun deleteStore(dbName: String)

    val sounds: SoundPlayer
    fun createTts(): KaraokeTtsManager
    fun createReminderScheduler(): QuestReminderScheduler

    /** Rövid felugró üzenet. */
    fun toast(text: String, long: Boolean = false)

    /** Szöveg megosztása (Androidon megosztás menü, böngészőben Web Share vagy vágólap). */
    fun shareText(subject: String, text: String)

    /** Beépített szöveges fájl (pl. "map/hungary_map.json") beolvasása. */
    suspend fun readAssetText(path: String): String

    /** Háttérszál a lassú műveletekhez (Androidon Dispatchers.IO, böngészőben a fő szál). */
    val ioDispatcher: CoroutineDispatcher
}
