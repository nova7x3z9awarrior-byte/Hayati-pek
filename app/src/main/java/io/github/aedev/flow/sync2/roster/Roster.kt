package io.github.aedev.flow.sync2.roster

import io.github.aedev.flow.sync.crypto.SyncBytes
import io.github.aedev.flow.sync.protocol.SyncSerialization
import io.github.aedev.flow.sync2.crypto.ProtocolError
import io.github.aedev.flow.sync2.crypto.reject
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * Part 1 compatibility foundation containing only the upstream roster entry types and strict
 * canonical JSON codec required by `GroupState.kt`. Cryptographic signature verification,
 * roster state transitions, and fork resolution belong to later integration parts.
 */
@Serializable
enum class Role {
    @SerialName("device")
    DEVICE,

    @SerialName("recovery")
    RECOVERY,
}

@Serializable
enum class Op(
    val rank: Int,
) {
    @SerialName("remove")
    REMOVE(0),

    @SerialName("leave")
    LEAVE(1),

    @SerialName("recovery")
    RECOVERY(2),

    @SerialName("restore")
    RESTORE(3),

    @SerialName("rotate")
    ROTATE(4),

    @SerialName("add")
    ADD(5),

    @SerialName("rename")
    RENAME(6),

    @SerialName("genesis")
    GENESIS(7),
}

@Serializable
data class Subject(
    val did: String,
    val sig: String,
    val kem: String,
    val role: Role,
)

@Serializable
data class EpochField(
    val n: Int,
    val kc: String,
    val to: List<String>,
)

/** The last object of a removed device's log that its removal accepts. */
@Serializable
data class Cut(
    val seq: Long,
    val hash: String,
)

@Serializable
data class Entry(
    val v: Int,
    val group: String,
    val seq: Long,
    val prev: String,
    val op: Op,
    val signer: String,
    val add: List<Subject>? = null,
    val remove: List<String>? = null,
    val cut: Map<String, Cut>? = null,
    val epoch: EpochField? = null,
    val meta: Map<String, String>? = null,
    val sigs: Map<String, String>,
)

// Strict: an unknown field is a malformed entry; absent fields are omitted, never null.
private val json = Json { explicitNulls = false }

fun entryJson(entry: Entry): JsonElement = json.encodeToJsonElement(Entry.serializer(), entry)

fun canonicalEntry(entry: Entry): String = SyncSerialization.canonicalJson(entryJson(entry))

private fun isHex(
    value: String,
    bytes: Int,
): Boolean = value.length == bytes * 2 && value.all { it in '0'..'9' || it in 'a'..'f' }

/** Strict unpadded base64url: only text that re-encodes to itself. */
fun b64(
    value: String,
    size: Int,
): ByteArray? =
    runCatching { SyncBytes.b64urlDecode(value) }
        .getOrNull()
        ?.takeIf { it.size == size && SyncBytes.b64urlEncode(it) == value }

/** A `meta` value, which is opaque past this: trailing bits and length stay unchecked, so it isn't decoded here (spec/protocol.md, Roster). */
private val META_VALUE = Regex("[A-Za-z0-9_-]+")

/** The largest integer every implementation reads exactly. */
private const val MAX_SEQ = (1L shl 53) - 1

private fun wellFormed(entry: Entry): Boolean {
    val dids = { list: List<String> -> list.isNotEmpty() && list.all { isHex(it, 16) } }
    return entry.v == 2 &&
        entry.seq >= 0 &&
        isHex(entry.group, 16) &&
        isHex(entry.prev, 32) &&
        isHex(entry.signer, 16) &&
        (
            entry.add?.let { add ->
                add.isNotEmpty() &&
                    add.all {
                        isHex(it.did, 16) && b64(it.sig, 32) != null && b64(it.kem, 32) != null
                    }
            }
                ?: true
        ) &&
        (entry.remove?.let(dids) ?: true) &&
        (
            entry.cut?.let { cut ->
                cut.isNotEmpty() && cut.all { (did, at) -> isHex(did, 16) && isHex(at.hash, 32) && at.seq in 1..MAX_SEQ }
            } ?: true
        ) &&
        (entry.epoch?.let { it.n >= 0 && b64(it.kc, 32) != null && dids(it.to) } ?: true) &&
        (
            entry.meta?.let { meta ->
                meta.isNotEmpty() && meta.all { (did, sealed) -> isHex(did, 16) && META_VALUE.matches(sealed) }
            } ?: true
        ) &&
        entry.sigs.all { (did, signature) -> isHex(did, 16) && b64(signature, 64) != null }
}

/**
 * Accepts only an entry that re-serializes to exactly the canonical JSON it came from, so no two
 * implementations can read one entry differently.
 */
fun parseEntry(value: JsonElement): Entry {
    if (value !is JsonObject) reject(ProtocolError.ROSTER_FORMAT)
    val entry =
        try {
            json.decodeFromJsonElement(Entry.serializer(), value)
        } catch (_: SerializationException) {
            reject(ProtocolError.ROSTER_FORMAT)
        } catch (_: IllegalArgumentException) {
            reject(ProtocolError.ROSTER_FORMAT)
        }
    if (!wellFormed(entry) || canonicalEntry(entry) != SyncSerialization.canonicalJson(value)) {
        reject(ProtocolError.ROSTER_FORMAT)
    }
    return entry
}
