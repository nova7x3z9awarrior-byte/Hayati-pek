package io.github.aedev.flow.sync2

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.aedev.flow.sync.crypto.SyncBytes
import io.github.aedev.flow.sync2.changes.IncomingBatch
import io.github.aedev.flow.sync2.data.AckRow
import io.github.aedev.flow.sync2.data.CollectedRow
import io.github.aedev.flow.sync2.data.ConsentRow
import io.github.aedev.flow.sync2.data.GroupRecord
import io.github.aedev.flow.sync2.data.HeldRow
import io.github.aedev.flow.sync2.data.KeptBatches
import io.github.aedev.flow.sync2.data.LanAddressRow
import io.github.aedev.flow.sync2.data.LinkReadRow
import io.github.aedev.flow.sync2.data.LinkRow
import io.github.aedev.flow.sync2.data.LinkedDatabase
import io.github.aedev.flow.sync2.data.LiveCounterRow
import io.github.aedev.flow.sync2.data.ManifestRow
import io.github.aedev.flow.sync2.data.ProfileLinkRow
import io.github.aedev.flow.sync2.data.ProfileNameRow
import io.github.aedev.flow.sync2.data.RosterPinRow
import io.github.aedev.flow.sync2.data.SentRecord
import io.github.aedev.flow.sync2.data.StreamRow
import io.github.aedev.flow.sync2.data.addEntries
import io.github.aedev.flow.sync2.data.observeEpoch
import io.github.aedev.flow.sync2.data.replaceRoster
import io.github.aedev.flow.sync2.data.toEntries
import io.github.aedev.flow.sync2.roster.Entry
import io.github.aedev.flow.sync2.roster.EpochField
import io.github.aedev.flow.sync2.roster.Op
import io.github.aedev.flow.sync2.roster.Role
import io.github.aedev.flow.sync2.roster.Subject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.nio.file.Files

/**
 * Local JVM/Robolectric tests for all LinkedDatabase DAOs and KeptBatches, including the two
 * upstream `SnapshotDaoTest` assertions.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class LinkedDatabaseDaoTest {
    private lateinit var db: LinkedDatabase
    private lateinit var tempDir: File

    @Before
    fun open() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, LinkedDatabase::class.java).build()
        tempDir = Files.createTempDirectory("linked_kept_test").toFile()
    }

    @After
    fun close() {
        db.close()
        tempDir.deleteRecursively()
    }

    // --- Upstream SnapshotDaoTest cases ---

    @Test
    fun the_first_note_starts_the_age_and_later_ones_only_add_bytes() =
        runTest {
            val snapshots = db.snapshots()
            snapshots.noteMerged("link", 100, nowMs = 1_000)
            snapshots.noteMerged("link", 50, nowMs = 9_000)
            val row = checkNotNull(snapshots.forLink("link"))
            assertEquals(1_000L, row.writtenMs)
            assertEquals(150L, row.mergedBytes)
        }

    @Test
    fun writing_a_snapshot_resets_the_bytes_and_the_age() =
        runTest {
            val snapshots = db.snapshots()
            snapshots.noteMerged("", 100, nowMs = 1_000)
            snapshots.written("", nowMs = 5_000)
            snapshots.noteMerged("", 7, nowMs = 6_000)
            val row = checkNotNull(snapshots.forLink(""))
            assertEquals(5_000L, row.writtenMs)
            assertEquals(7L, row.mergedBytes)
            snapshots.snapshotSoon()
            assertEquals(0L, checkNotNull(snapshots.forLink("")).writtenMs)
        }

    // --- GroupDao & Roster ---

    @Test
    fun group_roster_pins_and_transactional_streams() =
        runTest {
            val groups = db.groups()
            val did = "aa".repeat(16)
            val groupId = "bb".repeat(16)
            val key32 = SyncBytes.b64urlEncode(ByteArray(32) { 1 })
            val sig64 = SyncBytes.b64urlEncode(ByteArray(64) { 2 })

            val genesis =
                Entry(
                    v = 2,
                    group = groupId,
                    seq = 0,
                    prev = "00".repeat(32),
                    op = Op.GENESIS,
                    signer = did,
                    add = listOf(Subject(did, key32, key32, Role.DEVICE)),
                    epoch = EpochField(n = 0, kc = key32, to = listOf(did)),
                    sigs = mapOf(did to sig64),
                )
            val next = genesis.copy(seq = 1, op = Op.ROTATE, add = null, epoch = EpochField(n = 1, kc = key32, to = listOf(did)))

            groups.saveGroup(GroupRecord(groupId = groupId, storeUrl = "lan", instance = null, link = "l1"))
            groups.addEntries(listOf(genesis))
            assertEquals(0, groups.observeEpoch().first())

            groups.replaceRoster(listOf(genesis, next))
            assertEquals(2, groups.roster().toEntries().size)
            assertEquals(1, groups.observeEpoch().first())

            groups.addRosterPin(RosterPinRow("pinhash"))
            assertEquals(listOf("pinhash"), groups.rosterPins())

            groups.saveStreams(listOf(StreamRow(did, seq = 4, hash = "h4")), cursor = 9)
            assertEquals(9L, checkNotNull(groups.group()).cursor)
            assertEquals(listOf(StreamRow(did, seq = 4, hash = "h4")), groups.streams())

            groups.setLoginDue(2)
            groups.noteLogin(1)
            assertEquals(2, checkNotNull(groups.group()).loginDue)
            groups.noteLogin(2)
            assertNull(checkNotNull(groups.group()).loginDue)
        }

    // --- CollectionDao ---

    @Test
    fun collection_state_crud() =
        runTest {
            val col = db.collection()
            col.saveAcks(listOf(AckRow("d1", "{}")))
            col.addManifests(listOf(ManifestRow("d1", 10, "{}")))
            col.addLinks(listOf(LinkRow("\"l1\""), LinkRow("null")))
            col.setCollected(CollectedRow("d1", 5))

            assertEquals(1, col.acks().size)
            assertEquals(1, col.manifests().size)
            assertEquals(2, col.links().size)
            assertEquals(5L, col.collected().single().through)

            col.deleteManifest("d1", 10)
            assertTrue(col.manifests().isEmpty())
        }

    // --- HeldDao ---

    @Test
    fun held_dao_pages_by_cursor_and_ignores_duplicate_paths() =
        runTest {
            val held = db.held()
            held.add(HeldRow(path = "logs/a/1", size = 10))
            held.add(HeldRow(path = "logs/a/1", size = 99))
            held.add(HeldRow(path = "logs/a/2", size = 20))
            val page = held.after(after = 0, limit = 10)
            assertEquals(2, page.size)
            assertEquals(10L, page.first().size)
            assertEquals(listOf("logs/a/2"), held.after(page.first().cursor, limit = 10).map { it.path })

            held.remove("logs/a/1")
            assertEquals(listOf("logs/a/2"), held.paths())
        }

    // --- LanDao & LiveDao & SentDao ---

    @Test
    fun lan_live_and_sent_daos_persist_and_filter() =
        runTest {
            val lan = db.lan()
            lan.save(LanAddressRow("d1", "192.168.1.5", 4567))
            lan.save(LanAddressRow("d2", "192.168.1.6", 4567))
            assertEquals(listOf("d1"), lan.at("192.168.1.5", 4567))
            lan.keepOnly(listOf("d1"))
            assertEquals(listOf("d1"), lan.addresses().map { it.did })

            val live = db.live()
            assertNull(live.counter("d1"))
            live.setCounter(LiveCounterRow("d1", 7))
            assertEquals(7L, live.counter("d1"))
            live.setConsent(ConsentRow("d1", true))
            assertEquals(true, live.consent("d1"))
            assertEquals(listOf(ConsentRow("d1", true)), live.observeConsent().first())
            live.clearConsent("d1")
            assertNull(live.consent("d1"))

            val sent = db.sent()
            sent.upsert(
                listOf(
                    SentRecord("l1", "watch_history", "v1", "h1", 100),
                    SentRecord("l1", "watch_history", "v2", "h2", 250),
                ),
            )
            assertEquals(1, sent.forKeys("l1", "watch_history", listOf("v2")).size)
            assertEquals(250L, sent.lastSent("l1").single().sentAt)
        }

    // --- ProfileLinks & KeptBatches ---

    @Test
    fun profile_links_and_kept_batches_sync_db_and_files() =
        runTest {
            val profiles = db.profiles()
            profiles.saveGroup(GroupRecord(groupId = "g", storeUrl = "lan", instance = null, link = "l1"), profile = "p1")
            assertEquals("l1", profiles.linkOf("p1"))
            assertTrue(profiles.links().single().caughtUp)

            profiles.saveNames(listOf(ProfileNameRow("l1", "Work", "1:1:a", deleted = false)))
            assertEquals("Work", profiles.names().single().name)

            val read = LinkReadRow("l2", "d1", 3, "h3")
            profiles.updateReads(listOf(read), done = emptyList())
            assertEquals(listOf(read), profiles.reads())
            profiles.updateReads(emptyList(), done = listOf(read))
            assertTrue(profiles.reads().isEmpty())

            val kept = KeptBatches(tempDir, profiles)
            val batch1 = IncomingBatch("watch_history", "l2", "head1", 0, listOf("""{"videoId":"a"}"""))
            val batch2 = IncomingBatch("watch_history", "l2", "head2", 0, listOf("""{"videoId":"b"}"""))
            kept.keep("l2", "senderA", batch1)
            kept.keep("l2", "senderB", batch2)
            assertEquals(2, kept.count("l2"))

            val first = kept.first("l2")
            assertNotNull(first)
            assertEquals("senderA", first!!.sender)
            assertEquals(listOf("""{"videoId":"a"}"""), first.batch.lines)
            kept.applied(first)
            assertEquals(1, kept.count("l2"))
            assertFalse(File(tempDir, first.id.toString()).exists())

            kept.drop("l2")
            assertEquals(0, kept.count("l2"))
            assertNull(kept.first("l2"))

            // Orphan row whose file was deleted should be cleaned up automatically on first().
            kept.keep("l2", "senderC", batch1)
            val id = profiles.keptIds("l2").single()
            assertTrue(File(tempDir, id.toString()).delete())
            assertNull(kept.first("l2"))
            assertEquals(0, kept.count("l2"))
        }
}
