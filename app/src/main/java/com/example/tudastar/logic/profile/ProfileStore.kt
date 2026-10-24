package com.example.tudastar.logic.profile

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** Egy gyerek profilja (testvérek külön haladással, pajtással, csillagokkal). */
data class ChildProfile(val id: String, val name: String, val avatar: String)

/**
 * Profilonkénti tárolás: minden gyerek saját adatbázist és saját beállításfájlokat kap.
 * A legelső ("fő") profil a régi fájlneveket használja, így a meglévő haladás megmarad.
 */
object ProfileNames {
    const val MAIN = "main"

    fun prefs(base: String, profileId: String): String = if (profileId == MAIN) base else "${base}__$profileId"

    fun database(profileId: String): String = if (profileId == MAIN) "tudastar_v4.db" else "tudastar_$profileId.db"

    /** Az összes profilonkénti beállításfájl alapneve (mentéshez, törléshez). */
    val PROFILE_PREFS = listOf("tudastar_companion", "tudastar_daily", "tudastar_screentime", "tudastar_reading", "tudastar_games", "tudastar_badges")
}

/** A gyerekprofilok listája és az éppen aktív profil (közös, nem profilonkénti beállítás). */
class ProfileStore(private val context: Context) {

    private val prefs = context.getSharedPreferences("tudastar_profiles", Context.MODE_PRIVATE)

    val avatars = listOf("🦉", "🦊", "🐻", "🐱", "🐰", "🦄", "🐼", "🐸", "🐧", "🦁")

    fun profiles(): List<ChildProfile> {
        val raw = prefs.getString("profiles", null)
        if (raw == null) {
            // Első indítás: egy fő profil, a régi szülői beállításban megadott névvel
            val legacyName = context.getSharedPreferences("tudastar_parent", Context.MODE_PRIVATE).getString("child_name", "") ?: ""
            val main = ChildProfile(ProfileNames.MAIN, legacyName, "🦉")
            save(listOf(main))
            return listOf(main)
        }
        val arr = JSONArray(raw)
        return (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            ChildProfile(o.getString("id"), o.optString("name"), o.optString("avatar", "🦉"))
        }
    }

    private fun save(list: List<ChildProfile>) {
        val arr = JSONArray()
        list.forEach { arr.put(JSONObject().put("id", it.id).put("name", it.name).put("avatar", it.avatar)) }
        prefs.edit().putString("profiles", arr.toString()).apply()
    }

    var currentId: String
        get() = prefs.getString("current", ProfileNames.MAIN) ?: ProfileNames.MAIN
        set(value) = prefs.edit().putString("current", value).apply()

    fun current(): ChildProfile = profiles().firstOrNull { it.id == currentId } ?: profiles().first()

    fun add(name: String, avatar: String): ChildProfile {
        val profile = ChildProfile("p" + UUID.randomUUID().toString().take(8), name.trim(), avatar)
        save(profiles() + profile)
        return profile
    }

    fun update(profile: ChildProfile) = save(profiles().map { if (it.id == profile.id) profile else it })

    fun canDelete(id: String): Boolean = id != ProfileNames.MAIN && id != currentId

    /** Profil törlése az adataival együtt. A fő profil és az aktív profil nem törölhető. */
    fun delete(id: String): Boolean {
        if (!canDelete(id)) return false
        save(profiles().filter { it.id != id })
        context.deleteDatabase(ProfileNames.database(id))
        ProfileNames.PROFILE_PREFS.forEach { context.deleteSharedPreferences(ProfileNames.prefs(it, id)) }
        return true
    }
}
