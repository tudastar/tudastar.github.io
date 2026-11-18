package com.example.tudastar.logic.backup

import com.example.tudastar.platform.Time
import com.example.tudastar.platform.Platform
import com.example.tudastar.platform.Prefs
import com.example.tudastar.logic.profile.ProfileNames
import com.example.tudastar.logic.profile.ProfileStore
import com.example.tudastar.util.json.JSONArray
import com.example.tudastar.util.json.JSONObject

/**
 * Mentés és visszaállítás egyetlen JSON-fájlba (telefoncseréhez): minden gyerekprofil haladása,
 * pajtása, csillagai, beállításai, valamint a közös szülői beállítások. A tananyag nincs benne (az appban van).
 */
object BackupManager {
    private const val FORMAT = "tudastar-backup"
    private const val VERSION = 1
    private val SHARED_PREFS = listOf("tudastar_profiles", "tudastar_parent", "tudastar_reminder")

    fun export(platform: Platform, profiles: ProfileStore): String {
        val root = JSONObject().put("format", FORMAT).put("version", VERSION).put("createdAt", Time.nowMillis())
        root.put("shared", JSONObject().apply { SHARED_PREFS.forEach { put(it, prefsToJson(platform.prefs(it))) } })
        val list = JSONArray()
        profiles.profiles().forEach { p ->
            val prefs = JSONObject()
            ProfileNames.PROFILE_PREFS.forEach { base ->
                prefs.put(base, prefsToJson(platform.prefs(ProfileNames.prefs(base, p.id))))
            }
            val db = JSONObject(platform.store(ProfileNames.database(p.id)).exportUserTablesJson())
            list.put(JSONObject().put("id", p.id).put("prefs", prefs).put("db", db))
        }
        root.put("profiles", list)
        return root.toString()
    }

    /** Visszaállítás. Ha a fájl nem Tudástár-mentés, kivételt dob, mielőtt bármit módosítana. Siker esetén a profilok száma. */
    fun restore(platform: Platform, text: String): Int {
        val root = JSONObject(text)
        require(root.optString("format") == FORMAT) { "Ez nem Tudástár-mentés." }
        require(root.optInt("version") <= VERSION) { "A mentés egy újabb app-verzióból származik." }
        val shared = root.getJSONObject("shared")
        val profiles = root.getJSONArray("profiles")

        SHARED_PREFS.forEach { name -> shared.optJSONObject(name)?.let { jsonToPrefs(it, platform.prefs(name)) } }
        for (i in 0 until profiles.length()) {
            val p = profiles.getJSONObject(i)
            val id = p.getString("id")
            val prefs = p.getJSONObject("prefs")
            ProfileNames.PROFILE_PREFS.forEach { base ->
                prefs.optJSONObject(base)?.let { jsonToPrefs(it, platform.prefs(ProfileNames.prefs(base, id))) }
            }
            platform.store(ProfileNames.database(id)).importUserTablesJson(p.getJSONObject("db").toString())
        }
        return profiles.length()
    }

    internal fun prefsToJson(prefs: Prefs): JSONObject {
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

    internal fun jsonToPrefs(o: JSONObject, prefs: Prefs) {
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
