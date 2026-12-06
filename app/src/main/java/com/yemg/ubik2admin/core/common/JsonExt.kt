package com.yemg.ubik2admin.core.common

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

val AppJson = Json { ignoreUnknownKeys = true; isLenient = true; encodeDefaults = true }

fun JsonElement?.asObj(): JsonObject? = this as? JsonObject

/** Lectura tolerante: devuelve el primer campo presente entre varias claves posibles. */
fun JsonObject.str(vararg keys: String): String? =
    keys.firstNotNullOfOrNull { k -> (this[k] as? JsonPrimitive)?.contentOrNull }

fun JsonObject.dbl(vararg keys: String): Double? = str(*keys)?.toDoubleOrNull()
fun JsonObject.int(vararg keys: String): Int? = dbl(*keys)?.toInt()
fun JsonObject.bool(vararg keys: String): Boolean? = when (str(*keys)?.lowercase()) {
    "true", "1" -> true
    "false", "0" -> false
    else -> null
}

fun JsonObject.id(): String? = str("id", "_id") ?: (this["_id"] as? JsonObject)?.str("\$oid")

private val WRAPPERS = listOf("items", "data", "results", "products", "orders", "campaigns", "channels")

fun JsonElement?.items(): List<JsonObject> = when (this) {
    is JsonArray -> mapNotNull { it as? JsonObject }
    is JsonObject -> WRAPPERS.firstNotNullOfOrNull { k ->
        (this[k] as? JsonArray)?.mapNotNull { it as? JsonObject }
    } ?: emptyList()
    else -> emptyList()
}

/** Pares etiqueta/valor de los campos numéricos reales devueltos por el servidor (un nivel de anidación). */
fun JsonElement?.statPairs(): List<Pair<String, String>> {
    val root = (this as? JsonObject) ?: return emptyList()
    val out = mutableListOf<Pair<String, String>>()
    fun num(k: String, v: JsonElement) {
        val p = v as? JsonPrimitive ?: return
        if (!p.isString && p.content.toDoubleOrNull() != null) out += pretty(k) to p.content
    }
    for ((k, v) in root) {
        if (v is JsonObject) v.forEach { (k2, v2) -> num("$k · $k2", v2) } else num(k, v)
    }
    return out
}

private fun pretty(k: String) = k.replace('_', ' ').replaceFirstChar { it.uppercase() }
