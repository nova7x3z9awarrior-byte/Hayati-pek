package io.github.aedev.flow.sync2

import android.app.Application
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.aedev.flow.sync2.data.DEFAULT_PROFILE
import io.github.aedev.flow.sync2.data.LinkedDatabase
import io.github.aedev.flow.sync2.data.SentRecord
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

private const val WATCH_HISTORY_COLLECTION = "watch_history"
private const val TEST_LINK = "0123456789abcdef0123456789abcdef"

/** Upgrades run on real SQLite files, so each test starts from the schema an older build exported. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class LinkedDatabaseMigrationTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun v1_upgrades_cleanly_to_v10_preserving_data() =
        runTest {
            val name = "linked_migration_v1_to_v10"
            context.deleteDatabase(name)
            createAt(name, version = 1) {
                execSQL(
                    "INSERT INTO group_record (groupId, storeUrl, link, ownSeq, ownPrev, cursor, id) VALUES ('g1', 'lan', '$TEST_LINK', 3, 'prev', 42, 1)",
                )
                execSQL(
                    "INSERT INTO sent (collection, recordKey, hash, sentAt) VALUES ('$WATCH_HISTORY_COLLECTION', 'vid1', 'h1', 99)",
                )
            }
            val db = Room.databaseBuilder(context, LinkedDatabase::class.java, name).build()
            try {
                val group = db.groups().group()
                assertNotNull(group)
                assertEquals("g1", group!!.groupId)
                assertEquals("lan", group.storeUrl)
                assertEquals(TEST_LINK, group.link)
                assertEquals(3L, group.ownSeq)
                assertEquals(42L, group.serverCursor)
                assertEquals(0L, group.cursor)
                assertEquals(
                    listOf(SentRecord(TEST_LINK, WATCH_HISTORY_COLLECTION, "vid1", "h1", 99)),
                    db.sent().forCollection(TEST_LINK, WATCH_HISTORY_COLLECTION),
                )
            } finally {
                db.close()
                context.deleteDatabase(name)
            }
        }

    @Test
    fun v2_to_v3_hold_objects_moves_cursor_to_server_cursor() =
        runTest {
            val name = "linked_migration_v2_hold_objects"
            context.deleteDatabase(name)
            createAt(name, version = 2) {
                execSQL(
                    "INSERT INTO group_record (groupId, storeUrl, link, ownSeq, ownPrev, cursor, id) VALUES ('g2', 'https://sync.example', '$TEST_LINK', 5, 'p', 128, 1)",
                )
            }
            val db = Room.databaseBuilder(context, LinkedDatabase::class.java, name).build()
            try {
                val group = checkNotNull(db.groups().group())
                assertEquals(128L, group.serverCursor)
                assertEquals(0L, group.cursor)
                assertEquals(0L, group.uploaded)
            } finally {
                db.close()
                context.deleteDatabase(name)
            }
        }

    @Test
    fun the_group_link_becomes_default_s_with_what_was_sent() =
        runTest {
            val name = "linked_migration_v5_sent_per_link"
            context.deleteDatabase(name)
            createAt(name, version = 5) {
                execSQL(
                    "INSERT INTO group_record (groupId, storeUrl, link, ownSeq, ownPrev, cursor, id) VALUES ('g', 'memory', '$TEST_LINK', 0, '', 0, 1)",
                )
                execSQL("INSERT INTO sent (collection, recordKey, hash, sentAt) VALUES ('$WATCH_HISTORY_COLLECTION', 'a', 'h', 7)")
            }
            val db = Room.databaseBuilder(context, LinkedDatabase::class.java, name).build()
            try {
                assertEquals(
                    listOf(SentRecord(TEST_LINK, WATCH_HISTORY_COLLECTION, "a", "h", 7)),
                    db.sent().forCollection(TEST_LINK, WATCH_HISTORY_COLLECTION),
                )
                db.openHelper.readableDatabase.query("SELECT profile, link, caughtUp FROM profile_links").use {
                    assertTrue(it.moveToFirst())
                    assertEquals(listOf(DEFAULT_PROFILE, TEST_LINK, "1"), (0..2).map(it::getString))
                    assertFalse(it.moveToNext())
                }
            } finally {
                db.close()
                context.deleteDatabase(name)
            }
        }

    private fun createAt(
        name: String,
        version: Int,
        rows: SQLiteDatabase.() -> Unit,
    ) {
        val schema =
            Json
                .parseToJsonElement(File("schemas/${LinkedDatabase::class.qualifiedName}/$version.json").readText())
                .jsonObject
                .getValue("database")
                .jsonObject
        context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { db ->
            for (entity in schema.getValue("entities").jsonArray.map { it.jsonObject }) {
                val table = entity.text("tableName")
                db.execSQL(entity.text("createSql").replace("\${TABLE_NAME}", table))
                entity["indices"]?.jsonArray?.forEach { db.execSQL(it.jsonObject.text("createSql").replace("\${TABLE_NAME}", table)) }
            }
            schema.getValue("setupQueries").jsonArray.forEach { db.execSQL(it.jsonPrimitive.content) }
            db.rows()
            db.version = version
        }
    }

    private fun JsonObject.text(key: String) = getValue(key).jsonPrimitive.content
}
