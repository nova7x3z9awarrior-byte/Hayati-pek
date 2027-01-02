package io.github.aedev.flow.sync2.data

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.SQLiteConnection
import io.github.aedev.flow.data.profile.ProfileFiles
import io.github.aedev.flow.data.profile.StoreScope
import java.io.File

/**
 * Manual DI equivalent of upstream's Hilt `LinkedDatabaseModule`.
 *
 * One copy per device, shared by every profile: the group belongs to the device, not to a profile.
 * `LocalStore` wiring is deferred to the later store/roster integration part; [store] exposes the
 * device-scoped directory it will share with [KeptBatches] and [ForgetHeldOnReset].
 */
object LinkedDatabaseProvider {
    const val DATABASE_NAME = "linked_devices"

    fun provideLinkedDatabase(context: Context): LinkedDatabase {
        val appContext = context.applicationContext
        return Room
            .databaseBuilder(appContext, LinkedDatabase::class.java, DATABASE_NAME)
            .fallbackToDestructiveMigrationOnDowngrade(true)
            .addCallback(ForgetHeldOnReset(store(appContext)))
            .build()
    }

    fun provideKeptBatches(
        context: Context,
        db: LinkedDatabase,
    ): KeptBatches = KeptBatches(File(store(context.applicationContext), "kept"), db.profiles())

    fun store(context: Context): File =
        ProfileFiles.file(context.applicationContext, StoreScope.DEVICE, "linked_store")
}

/**
 * An older build that finds a newer schema starts the database empty (#1854). Linking again makes fresh
 * keys, so only what the device held of its old group has to go with it.
 */
internal class ForgetHeldOnReset(
    private val root: File,
) : RoomDatabase.Callback() {
    override fun onDestructiveMigration(connection: SQLiteConnection) {
        root.deleteRecursively()
    }
}
