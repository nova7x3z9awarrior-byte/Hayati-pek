package io.github.aedev.flow.sync.protocol

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * Minimal Part 1 compatibility foundation for canonical JSON encoding used by [GroupState] and
 * [KeptBatches]. Full FLOW-SYNC/1 collection serialization and hashing belong to a later part.
 */
object SyncSerialization {
    private val json =
        Json {
            encodeDefaults = true
            ignoreUnknownKeys = true
            isLenient = true
            coerceInputValues = true
        }

    /** Recursively re-key every JSON object in ascending key order. */
    private fun canonicalize(e: JsonElement): JsonElement =
        when (e) {
            is JsonObject -> {
                JsonObject(
                    e.entries.sortedBy { it.key }.associateTo(LinkedHashMap()) { it.key to canonicalize(it.value) },
                )
            }

            is JsonArray -> {
                JsonArray(e.map { canonicalize(it) })
            }

            else -> {
                e
            }
        }

    /** Compact, sorted-key canonical JSON, shared by FLOW-SYNC/1 records and FLOW-SYNC/2 messages. */
    fun canonicalJson(element: JsonElement): String = json.encodeToString(JsonElement.serializer(), canonicalize(element))
}
