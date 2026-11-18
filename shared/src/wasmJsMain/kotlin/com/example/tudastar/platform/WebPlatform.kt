package com.example.tudastar.platform

import com.example.tudastar.data.local.ContentData
import com.example.tudastar.data.local.ContentParser
import com.example.tudastar.data.local.MemoryTudastarStore
import com.example.tudastar.data.local.TudastarStore
import com.example.tudastar.notifications.NoReminderScheduler
import com.example.tudastar.notifications.QuestReminderScheduler
import com.example.tudastar.ui.util.KaraokeTtsManager
import com.example.tudastar.util.json.JSONArray
import com.example.tudastar.util.json.JSONObject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.await
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private const val KEY_PREFIX = "tudastar:"

/** A böngészős változat szolgáltatásai: minden adat a böngésző localStorage-ában marad, szerver nincs. */
class WebPlatform : Platform {

    override val isWeb = true

    private val prefsCache = mutableMapOf<String, WebPrefs>()
    private val stores = mutableMapOf<String, MemoryTudastarStore>()

    override fun prefs(name: String): Prefs = prefsCache.getOrPut(name) { WebPrefs(KEY_PREFIX + "prefs:" + name) }

    override fun deletePrefs(name: String) {
        prefsCache.remove(name)
        lsRemove(KEY_PREFIX + "prefs:" + name)
    }

    override fun store(dbName: String): TudastarStore = stores.getOrPut(dbName) {
        val key = KEY_PREFIX + "db:" + dbName
        MemoryTudastarStore(
            loadContent = { WebContent.load() },
            loadSaved = { lsGet(key) },
            persist = { json -> if (!lsSet(key, json)) toast("⚠️ A böngésző nem engedi menteni a haladást (privát ablak vagy megtelt tárhely).", long = true) }
        )
    }

    override fun deleteStore(dbName: String) {
        stores.remove(dbName)
        lsRemove(KEY_PREFIX + "db:" + dbName)
    }

    override val sounds: SoundPlayer = WebSoundPlayer()

    override fun createTts(): KaraokeTtsManager = WebTtsEngine()

    override fun createReminderScheduler(): QuestReminderScheduler = NoReminderScheduler()

    override fun toast(text: String, long: Boolean) = showToast(text, if (long) 3500 else 2000)

    override fun shareText(subject: String, text: String) =
        shareTextJs(subject, text) { toast("📋 A jelentés a vágólapra került – beillesztheted egy üzenetbe.", long = true) }

    override suspend fun readAssetText(path: String): String = fetchText(path).await<JsString>().toString()

    // A böngészőben egy szál van; a Default dispatcher a fő eseményhurkon fut
    override val ioDispatcher: CoroutineDispatcher = Dispatchers.Default
}

/** A tananyag egyszeri letöltése és feldolgozása (minden profil ugyanazt használja). */
private object WebContent {
    private val mutex = Mutex()
    private var data: ContentData? = null

    suspend fun load(): ContentData = mutex.withLock {
        data ?: run {
            val index = JSONObject(fetchText("content/index.json").await<JsString>().toString())
            val files = mutableListOf<ContentParser.FileContent>()
            for ((dir, expansion) in listOf("content" to false, "content_2felev" to true)) {
                val names = index.optJSONArray(dir) ?: JSONArray()
                for (i in 0 until names.length()) {
                    val text = fetchText("$dir/${names.getString(i)}").await<JsString>().toString()
                    files += ContentParser.parseFile(text, isExpansion = expansion)
                }
            }
            ContentParser.merge(files).also { data = it }
        }
    }
}

/**
 * localStorage alapú Prefs: egy beállításfájl egy kulcs, értéke {"kulcs":{"t":"i","v":3}, ...}
 * (ugyanaz a típusos formátum, mint a mentésben).
 */
private class WebPrefs(private val storageKey: String) : Prefs {

    private val values: MutableMap<String, Any> = load()

    private fun load(): MutableMap<String, Any> {
        val out = LinkedHashMap<String, Any>()
        val raw = lsGet(storageKey) ?: return out
        runCatching {
            val o = JSONObject(raw)
            o.keys().forEach { key ->
                val typed = o.getJSONObject(key)
                val v: Any? = when (typed.getString("t")) {
                    "b" -> typed.getBoolean("v")
                    "i" -> typed.getInt("v")
                    "l" -> typed.getLong("v")
                    "f" -> typed.getDouble("v").toFloat()
                    "s" -> typed.getString("v")
                    "set" -> typed.getJSONArray("v").let { arr -> (0 until arr.length()).map { arr.getString(it) }.toSet() }
                    else -> null
                }
                if (v != null) out[key] = v
            }
        }
        return out
    }

    private fun persist() {
        val o = JSONObject()
        values.forEach { (key, value) ->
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
        lsSet(storageKey, o.toString())
    }

    override fun getString(key: String, defValue: String?) = values[key] as? String ?: defValue
    override fun getInt(key: String, defValue: Int) = (values[key] as? Number)?.toInt() ?: defValue
    override fun getLong(key: String, defValue: Long) = (values[key] as? Number)?.toLong() ?: defValue
    override fun getFloat(key: String, defValue: Float) = (values[key] as? Number)?.toFloat() ?: defValue
    override fun getBoolean(key: String, defValue: Boolean) = values[key] as? Boolean ?: defValue

    @Suppress("UNCHECKED_CAST")
    override fun getStringSet(key: String, defValues: Set<String>?): Set<String>? = (values[key] as? Set<String>)?.toSet() ?: defValues

    override fun contains(key: String) = values.containsKey(key)
    override val all: Map<String, Any?> get() = values.toMap()

    override fun edit(): Prefs.Editor = Editor()

    /** Mint a SharedPreferences.Editor: a változások az apply/commit hívásakor érvényesülnek. */
    private inner class Editor : Prefs.Editor {
        private val changes = LinkedHashMap<String, Any?>()
        private var clearAll = false

        override fun putString(key: String, value: String?) = apply { changes[key] = value }
        override fun putInt(key: String, value: Int) = apply { changes[key] = value }
        override fun putLong(key: String, value: Long) = apply { changes[key] = value }
        override fun putFloat(key: String, value: Float) = apply { changes[key] = value }
        override fun putBoolean(key: String, value: Boolean) = apply { changes[key] = value }
        override fun putStringSet(key: String, values: Set<String>?) = apply { changes[key] = values?.toSet() }
        override fun remove(key: String) = apply { changes[key] = null }
        override fun clear() = apply { clearAll = true }

        override fun apply() {
            commit()
        }

        override fun commit(): Boolean {
            if (clearAll) values.clear()
            changes.forEach { (k, v) -> if (v == null) values.remove(k) else values[k] = v }
            persist()
            return true
        }
    }
}

private class WebSoundPlayer : SoundPlayer {
    init {
        Sound.entries.forEach { preloadSound(it.fileName) }
    }

    override fun play(sound: Sound, volume: Float) = playSound(sound.fileName, volume.toDouble())
}

/** Felolvasás a böngésző beszédmotorjával (Web Speech API), mondatonkénti kiemeléssel. */
private class WebTtsEngine : KaraokeTtsManager {
    private val _isPlaying = MutableStateFlow(false)
    override val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _currentSentenceIndex = MutableStateFlow(-1)
    override val currentSentenceIndex: StateFlow<Int> = _currentSentenceIndex.asStateFlow()

    private val _speechRate = MutableStateFlow(0.9f)
    override val speechRate: StateFlow<Float> = _speechRate.asStateFlow()

    private var sentences: List<String> = emptyList()

    // Minden felolvasás saját sorszámot kap, hogy a leállított felolvasás késve érkező eseményei ne zavarjanak
    private var generation = 0

    override fun readCardSentences(textList: List<String>) {
        if (!ttsSupported()) {
            showToast("A felolvasást ez a böngésző nem támogatja.", 3000)
            return
        }
        stop()
        sentences = textList.filter { it.isNotBlank() }
        if (sentences.isEmpty()) return
        val gen = ++generation
        _isPlaying.value = true
        sentences.forEachIndexed { i, sentence ->
            ttsSpeak(
                sentence, _speechRate.value.toDouble(), i,
                onStart = { idx -> if (gen == generation) { _currentSentenceIndex.value = idx; _isPlaying.value = true } },
                onEnd = { idx -> if (gen == generation && idx >= sentences.size - 1) { _isPlaying.value = false; _currentSentenceIndex.value = -1 } },
                onError = { _ -> if (gen == generation) { _isPlaying.value = false; _currentSentenceIndex.value = -1 } }
            )
        }
    }

    override fun stop() {
        generation++
        ttsCancel()
        _isPlaying.value = false
        _currentSentenceIndex.value = -1
    }

    override fun setSpeed(speed: Float) {
        _speechRate.value = speed
    }

    override fun shutdown() = stop()
}
