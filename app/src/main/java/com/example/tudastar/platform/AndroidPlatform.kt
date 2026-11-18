package com.example.tudastar.platform

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.widget.Toast
import com.example.tudastar.data.local.TudastarDatabaseHelper
import com.example.tudastar.data.local.TudastarStore
import com.example.tudastar.notifications.AndroidQuestReminderScheduler
import com.example.tudastar.notifications.QuestReminderScheduler
import com.example.tudastar.ui.util.KaraokeTtsManager
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Az Android-specifikus szolgáltatások a közös kód számára. */
class AndroidPlatform(private val context: Context) : Platform {

    override val isWeb = false

    override fun prefs(name: String): Prefs = AndroidPrefs(context.getSharedPreferences(name, Context.MODE_PRIVATE))

    override fun deletePrefs(name: String) {
        context.deleteSharedPreferences(name)
    }

    override fun store(dbName: String): TudastarStore = TudastarDatabaseHelper.getInstance(context, dbName)

    override fun deleteStore(dbName: String) {
        context.deleteDatabase(dbName)
    }

    override val sounds: SoundPlayer by lazy { AndroidSoundPlayer(context) }

    override fun createTts(): KaraokeTtsManager = AndroidTtsEngine(context)

    override fun createReminderScheduler(): QuestReminderScheduler = AndroidQuestReminderScheduler(context)

    override fun toast(text: String, long: Boolean) {
        Toast.makeText(context, text, if (long) Toast.LENGTH_LONG else Toast.LENGTH_SHORT).show()
    }

    override fun shareText(subject: String, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, subject).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    override suspend fun readAssetText(path: String): String = withContext(Dispatchers.IO) {
        context.assets.open(path).use { it.readBytes().toString(Charsets.UTF_8) }
    }

    override val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
}

/** A SharedPreferences a közös Prefs felület mögött (a meglévő telefonos adatok változatlanul megmaradnak). */
private class AndroidPrefs(private val p: SharedPreferences) : Prefs {
    override fun getString(key: String, defValue: String?) = p.getString(key, defValue)
    override fun getInt(key: String, defValue: Int) = p.getInt(key, defValue)
    override fun getLong(key: String, defValue: Long) = p.getLong(key, defValue)
    override fun getFloat(key: String, defValue: Float) = p.getFloat(key, defValue)
    override fun getBoolean(key: String, defValue: Boolean) = p.getBoolean(key, defValue)
    override fun getStringSet(key: String, defValues: Set<String>?): Set<String>? = p.getStringSet(key, defValues)
    override fun contains(key: String) = p.contains(key)
    override val all: Map<String, Any?> get() = p.all
    override fun edit(): Prefs.Editor = Editor(p.edit())

    private class Editor(private val e: SharedPreferences.Editor) : Prefs.Editor {
        override fun putString(key: String, value: String?) = apply { e.putString(key, value) }
        override fun putInt(key: String, value: Int) = apply { e.putInt(key, value) }
        override fun putLong(key: String, value: Long) = apply { e.putLong(key, value) }
        override fun putFloat(key: String, value: Float) = apply { e.putFloat(key, value) }
        override fun putBoolean(key: String, value: Boolean) = apply { e.putBoolean(key, value) }
        override fun putStringSet(key: String, values: Set<String>?) = apply { e.putStringSet(key, values) }
        override fun remove(key: String) = apply { e.remove(key) }
        override fun clear() = apply { e.clear() }
        override fun apply() = e.apply()
        override fun commit() = e.commit()
    }
}
