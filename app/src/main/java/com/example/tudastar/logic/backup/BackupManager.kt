package com.example.tudastar.logic.backup

import android.content.Context
import android.content.SharedPreferences
import com.example.tudastar.data.local.TudastarDatabaseHelper
import com.example.tudastar.logic.profile.ProfileNames
import com.example.tudastar.logic.profile.ProfileStore
import org.json.JSONArray
import org.json.JSONObject
import java.io.InputStream
import java.io.OutputStream

/**
 * Mentés és visszaállítás egyetlen JSON-fájlba (telefoncseréhez): minden gyerekprofil haladása,
 * pajtása, csillagai, beállításai, valamint a közös szülői beállítások. A tananyag nincs benne (az appban van).
 */
object BackupManager {
    private const val FORMAT = "tudastar-backup"
    private const val VERSION = 1
    private val SHARED_PREFS = listOf("tudastar_profiles", "tudastar_parent", "tudastar_reminder")

    fun export(context: Context, profiles: ProfileStore, out: OutputStream) {
        val root = JSONObject().put("format", FORMAT).put("version", VERSION).put("createdAt", System.currentTimeMillis())
        root.put("shared", JSONObject().apply { SHARED_PREFS.forEach { put(it, prefsToJson(context.getSharedPreferences(it, Context.MODE_PRIVATE))) } })
        val list = JSONArray()
        profiles.profiles().forEach { p ->
            val prefs = JSONObject()
            ProfileNames.PROFILE_PREFS.forEach { base ->
                prefs.put(base, prefsToJson(context.getSharedPreferences(ProfileNames.prefs(base, p.id), Context.MODE_PRIVATE)))
            }
            val db = TudastarDatabaseHelper.getInstance(context, ProfileNames.database(p.id)).exportUserTables()
            list.put(JSONObject().put("id", p.id).put("prefs", prefs).put("db", db))
        }
        root.put("profiles", list)
        out.bufferedWriter(Charsets.UTF_8).use { it.write(root.toString()) }
    }

    /** Visszaállítás. Ha a fájl nem Tudástár-mentés, kivételt dob, mielőtt bármit módosítana. Siker esetén a profilok száma. */
    fun restore(context: Context, input: InputStream): Int {
        val root = JSONObject(input.bufferedReader(Charsets.UTF_8).use { it.readText() })
        require(root.optString("format") == FORMAT) { "Ez nem Tudástár-mentés." }
        require(root.optInt("version") <= VERSION) { "A mentés egy újabb app-verzióból származik." }
        val shared = root.getJSONObject("shared")
        val profiles = root.getJSONArray("profiles")

        SHARED_PREFS.forEach { name -> shared.optJSONObject(name)?.let { jsonToPrefs(it, context.getSharedPreferences(name, Context.MODE_PRIVATE)) } }
        for (i in 0 until profiles.length()) {
            val p = profiles.getJSONObject(i)
            val id = p.getString("id")
            val prefs = p.getJSONObject("prefs")
            ProfileNames.PROFILE_PREFS.forEach { base ->
                prefs.optJSONObject(base)?.let { jsonToPrefs(it, context.getSharedPreferences(ProfileNames.prefs(base, id), Context.MODE_PRIVATE)) }
            }
            TudastarDatabaseHelper.getInstance(context, ProfileNames.database(id)).importUserTables(p.getJSONObject("db"))
        }
        return profiles.length()
    }

    internal fun prefsToJson(prefs: SharedPreferences): JSONObject {
        val o = JSONObject()
        prefs.all.forEach { (key, value) ->
            val typed = when (value) {
                is Boolean -> JSONObject().put("t", "b").put("v", value)
                is Int -> JSONObject().put("t", "i").put("v", value)
                is Long -> JSONObject().put("t", "l").put("v", value)
                is Float -> JSONObject().put("t", "f").put("v", value.toDouble())
                is String -> JSONObject().put("t", "s").put("v", value)
                is Set<*> -> JSONObject().put("t", "set").put("v", JSONArray(value.map { it.toString() }))
                else -> null
            }
            if (typed != null) o.put(key, typed)
        }
        return o
    }

    internal fun jsonToPrefs(o: JSONObject, prefs: SharedPreferences) {
        val e = prefs.edit().clear()
        o.keys().forEach { key ->
            val typed = o.getJSONObject(key)
            when (typed.getString("t")) {
                "b" -> e.putBoolean(key, typed.getBoolean("v"))
                "i" -> e.putInt(key, typed.getInt("v"))
                "l" -> e.putLong(key, typed.getLong("v"))
                "f" -> e.putFloat(key, typed.getDouble("v").toFloat())
                "s" -> e.putString(key, typed.getString("v"))
                "set" -> typed.getJSONArray("v").let { arr -> e.putStringSet(key, (0 until arr.length()).map { arr.getString(it) }.toSet()) }
            }
        }
        e.commit()
    }
}
