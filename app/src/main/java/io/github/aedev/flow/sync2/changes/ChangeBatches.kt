package io.github.aedev.flow.sync2.changes

import io.github.aedev.flow.sync.protocol.SyncSerialization
import io.github.aedev.flow.sync2.crypto.ProtocolError
import io.github.aedev.flow.sync2.crypto.reject
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream

/**
 * Part 1 compatibility foundation containing only the batch wire types and encode/decode helpers
 * required by `KeptBatches.kt`. Record-level validation (`SyncSerialization.checkRecords`),
 * outgoing batch generation, and merge/apply logic belong to the later sync engine part.
 */
@Serializable
private class BatchHeader(
    val collection: String,
    val head: String,
    val link: String?,
)

/** A batch read back: its collection, link, the roster head it names, and its records. */
class IncomingBatch(
    val collection: String,
    val link: String?,
    val head: String,
    /** The batch's length in bytes, which counts toward the next snapshot. */
    val size: Int,
    val lines: List<String>,
)

fun batchContent(
    collection: String,
    head: String,
    link: String?,
    lines: List<String>,
): ByteArray {
    val header = SyncSerialization.canonicalJson(Json.encodeToJsonElement(BatchHeader.serializer(), BatchHeader(collection, head, link)))
    val out = ByteArrayOutputStream()
    out.write(header.toByteArray(Charsets.UTF_8))
    for (line in lines) {
        out.write('\n'.code)
        out.write(line.toByteArray(Charsets.UTF_8))
    }
    return out.toByteArray()
}

fun parseBatch(content: ByteArray): IncomingBatch {
    val lines = content.toString(Charsets.UTF_8).split('\n')
    val header =
        try {
            Json.decodeFromString(BatchHeader.serializer(), lines.first())
        } catch (_: IllegalArgumentException) {
            reject(ProtocolError.PAYLOAD)
        }
    val records = lines.drop(1).filter { it.isNotEmpty() }
    return IncomingBatch(header.collection, header.link, header.head, content.size, records)
}
