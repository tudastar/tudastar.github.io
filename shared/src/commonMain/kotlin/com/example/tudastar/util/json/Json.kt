package com.example.tudastar.util.json

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.longOrNull

/**
 * Az org.json (Android) API-jának közös Kotlin megvalósítása, a kotlinx.serialization-re építve.
 * Csak azt tudja, amit az app használ; a viselkedés (opt*, get*, hibák) az org.json-t követi.
 */
class JSONException(message: String) : RuntimeException(message)

/** A JSON null megfelelője (org.json: JSONObject.NULL). */
object JSONNull {
    override fun toString() = "null"
}

private fun toElement(v: Any?): JsonElement = when (v) {
    null, JSONNull -> JsonNull
    is JSONObject -> JsonObject(v.map.mapValues { toElement(it.value) })
    is JSONArray -> JsonArray(v.list.map { toElement(it) })
    is String -> JsonPrimitive(v)
    is Boolean -> JsonPrimitive(v)
    is Int -> JsonPrimitive(v)
    is Long -> JsonPrimitive(v)
    is Float -> JsonPrimitive(v.toDouble())
    is Double -> JsonPrimitive(v)
    is Number -> JsonPrimitive(v.toDouble())
    is Collection<*> -> JsonArray(v.map { toElement(it) })
    else -> JsonPrimitive(v.toString())
}

private fun fromElement(e: JsonElement): Any = when (e) {
    is JsonNull -> JSONNull
    is JsonObject -> JSONObject().also { o -> e.forEach { (k, v) -> o.map[k] = fromElement(v) } }
    is JsonArray -> JSONArray().also { a -> e.forEach { a.list += fromElement(it) } }
    is JsonPrimitive -> when {
        e.isString -> e.content
        e.booleanOrNull != null -> e.booleanOrNull!!
        else -> e.longOrNull?.let { if (it in Int.MIN_VALUE..Int.MAX_VALUE) it.toInt() else it } ?: e.content.toDouble()
    }
}

private fun parse(text: String): JsonElement = try {
    Json.parseToJsonElement(text)
} catch (e: Exception) {
    throw JSONException("Hibás JSON: ${e.message}")
}

private fun asInt(v: Any?): Int? = when (v) {
    is Number -> v.toInt()
    is String -> v.toIntOrNull() ?: v.toDoubleOrNull()?.toInt()
    else -> null
}

private fun asLong(v: Any?): Long? = when (v) {
    is Number -> v.toLong()
    is String -> v.toLongOrNull() ?: v.toDoubleOrNull()?.toLong()
    else -> null
}

private fun asDouble(v: Any?): Double? = when (v) {
    is Number -> v.toDouble()
    is String -> v.toDoubleOrNull()
    else -> null
}

private fun asBoolean(v: Any?): Boolean? = when (v) {
    is Boolean -> v
    is String -> when (v.lowercase()) { "true" -> true; "false" -> false; else -> null }
    else -> null
}

class JSONObject() {
    internal val map: LinkedHashMap<String, Any> = LinkedHashMap()

    constructor(text: String) : this() {
        val e = parse(text)
        if (e !is JsonObject) throw JSONException("Nem JSON objektum")
        e.forEach { (k, v) -> map[k] = fromElement(v) }
    }

    fun put(key: String, value: Any?): JSONObject {
        if (value == null) map.remove(key) else map[key] = value
        return this
    }

    fun has(key: String): Boolean = map.containsKey(key)
    fun isNull(key: String): Boolean = map[key].let { it == null || it == JSONNull }
    fun keys(): Iterator<String> = map.keys.toList().iterator()
    fun length(): Int = map.size
    fun remove(key: String): Any? = map.remove(key)

    fun get(key: String): Any = map[key] ?: throw JSONException("Nincs ilyen kulcs: $key")
    fun opt(key: String): Any? = map[key]

    fun getString(key: String): String = when (val v = get(key)) {
        is String -> v
        JSONNull -> throw JSONException("$key: null")
        else -> v.toString()
    }

    fun optString(key: String, fallback: String = ""): String = when (val v = map[key]) {
        null, JSONNull -> fallback
        else -> v.toString()
    }

    fun getInt(key: String): Int = asInt(get(key)) ?: throw JSONException("$key nem szám")
    fun optInt(key: String, fallback: Int = 0): Int = asInt(map[key]) ?: fallback
    fun getLong(key: String): Long = asLong(get(key)) ?: throw JSONException("$key nem szám")
    fun optLong(key: String, fallback: Long = 0L): Long = asLong(map[key]) ?: fallback
    fun getDouble(key: String): Double = asDouble(get(key)) ?: throw JSONException("$key nem szám")
    fun optDouble(key: String, fallback: Double = Double.NaN): Double = asDouble(map[key]) ?: fallback
    fun getBoolean(key: String): Boolean = asBoolean(get(key)) ?: throw JSONException("$key nem logikai érték")
    fun optBoolean(key: String, fallback: Boolean = false): Boolean = asBoolean(map[key]) ?: fallback

    fun getJSONObject(key: String): JSONObject = get(key) as? JSONObject ?: throw JSONException("$key nem objektum")
    fun optJSONObject(key: String): JSONObject? = map[key] as? JSONObject
    fun getJSONArray(key: String): JSONArray = get(key) as? JSONArray ?: throw JSONException("$key nem tömb")
    fun optJSONArray(key: String): JSONArray? = map[key] as? JSONArray

    override fun toString(): String = toElement(this).toString()
}

class JSONArray() {
    internal val list: MutableList<Any> = mutableListOf()

    constructor(text: String) : this() {
        val e = parse(text)
        if (e !is JsonArray) throw JSONException("Nem JSON tömb")
        e.forEach { list += fromElement(it) }
    }

    constructor(values: Collection<*>) : this() {
        values.forEach { list += (it ?: JSONNull) }
    }

    fun put(value: Any?): JSONArray {
        list += (value ?: JSONNull)
        return this
    }

    fun length(): Int = list.size

    fun get(index: Int): Any = list.getOrNull(index) ?: throw JSONException("Nincs $index. elem")
    fun opt(index: Int): Any? = list.getOrNull(index)

    fun getString(index: Int): String = when (val v = get(index)) {
        is String -> v
        else -> v.toString()
    }

    fun optString(index: Int, fallback: String = ""): String = list.getOrNull(index)?.takeIf { it != JSONNull }?.toString() ?: fallback
    fun getInt(index: Int): Int = asInt(get(index)) ?: throw JSONException("$index. elem nem szám")
    fun getLong(index: Int): Long = asLong(get(index)) ?: throw JSONException("$index. elem nem szám")
    fun getDouble(index: Int): Double = asDouble(get(index)) ?: throw JSONException("$index. elem nem szám")
    fun getBoolean(index: Int): Boolean = asBoolean(get(index)) ?: throw JSONException("$index. elem nem logikai érték")
    fun getJSONObject(index: Int): JSONObject = get(index) as? JSONObject ?: throw JSONException("$index. elem nem objektum")
    fun optJSONObject(index: Int): JSONObject? = list.getOrNull(index) as? JSONObject
    fun getJSONArray(index: Int): JSONArray = get(index) as? JSONArray ?: throw JSONException("$index. elem nem tömb")

    override fun toString(): String = toElement(this).toString()
}
