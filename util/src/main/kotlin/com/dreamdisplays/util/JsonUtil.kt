package com.dreamdisplays.util

import com.dreamdisplays.util.json.DreamJson
import kotlinx.serialization.json.*

/**
 * @return [this] as a JSON object, or `null` when it has another shape.
 */
fun JsonElement?.asJsonObjectOrNull(): JsonObject? = this as? JsonObject

/**
 * @return [this] as a JSON array, or `null` when it has another shape.
 */
fun JsonElement?.asJsonArrayOrNull(): JsonArray? = this as? JsonArray

/**
 * @return the object value of [key], or `null` when missing / wrong-shaped.
 */
fun JsonObject.obj(key: String): JsonObject? = this[key].asJsonObjectOrNull()

/**
 * @return the array value of [key], or `null` when missing / wrong-shaped.
 */
fun JsonObject.array(key: String): JsonArray? = this[key].asJsonArrayOrNull()

/**
 * @return the string value of [key], or `null` if absent, JSON-`null`, or not a primitive.
 */
fun JsonObject.optString(key: String): String? {
    val value = this[key] ?: return null
    if (value is JsonNull) return null
    return runCatching { value.jsonPrimitive.content }.getOrNull()
}

/**
 * @return the int value of [key], or `null` if absent, JSON-`null`, or not numeric.
 */
fun JsonObject.optInt(key: String): Int? {
    val value = this[key] ?: return null
    if (value is JsonNull) return null
    return runCatching { value.jsonPrimitive.intOrNull }.getOrNull()
}

/**
 * @return the long value of [key], or `null` if absent, JSON-`null`, or not numeric.
 */
fun JsonObject.optLong(key: String): Long? {
    val value = this[key] ?: return null
    if (value is JsonNull) return null
    return runCatching { value.jsonPrimitive.longOrNull }.getOrNull()
}

/**
 * @return the double value of [key], or `null` if absent, JSON-`null`, or not numeric.
 */
fun JsonObject.optDouble(key: String): Double? {
    val value = this[key] ?: return null
    if (value is JsonNull) return null
    return runCatching { value.jsonPrimitive.doubleOrNull }.getOrNull()
}

/**
 * @return the boolean value of [key], or [default] if absent, JSON-`null`, or not a boolean.
 */
fun JsonObject.optBoolean(key: String, default: Boolean = false): Boolean {
    val value = this[key] ?: return default
    if (value is JsonNull) return default
    return runCatching { value.jsonPrimitive.booleanOrNull }.getOrNull() ?: default
}

/**
 * Converts a `kotlinx.serialization` JSON tree into ordinary `Kotlin` values.
 */
fun JsonElement.toPlainJsonValue(): Any? = when (this) {
    JsonNull -> null
    is JsonObject -> entries.associate { (key, value) -> key to value.toPlainJsonValue() }
    is JsonArray -> map { it.toPlainJsonValue() }
    is JsonPrimitive -> when {
        isString -> content
        booleanOrNull != null -> booleanOrNull
        longOrNull != null -> longOrNull
        doubleOrNull != null -> doubleOrNull
        else -> content
    }
}

/**
 * Converts ordinary Kotlin JSON-like values into a `kotlinx.serialization` JSON tree.
 */
fun Any?.toJsonElement(): JsonElement = when (this) {
    null -> JsonNull
    is JsonElement -> this
    is Map<*, *> -> buildJsonObject {
        this@toJsonElement.forEach { (key, value) ->
            put(key.toString(), value.toJsonElement())
        }
    }

    is Iterable<*> -> buildJsonArray {
        this@toJsonElement.forEach { add(it.toJsonElement()) }
    }

    is Array<*> -> buildJsonArray {
        this@toJsonElement.forEach { add(it.toJsonElement()) }
    }

    is Boolean -> JsonPrimitive(this)
    is Number -> JsonPrimitive(this)
    is String -> JsonPrimitive(this)
    else -> JsonPrimitive(toString())
}

/**
 * Serializes ordinary `Kotlin` JSON-like values with the project's shared JSON settings.
 */
fun Any?.toJsonString(): String =
    DreamJson.compact.encodeToString(JsonElement.serializer(), toJsonElement())
