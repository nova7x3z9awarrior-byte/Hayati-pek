package io.github.aedev.flow.player

import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Minimal Part 2 compatibility bridge matching upstream `PlaybackTarget` surface required by
 * `sync2/live/` (`LocalPlayback`, `NowPlaying`, `RemoteDriver`). Full player routing arrives in
 * the later Media3 player integration part.
 */
interface RemotePlayer {
    val playing: Boolean
    val queue: List<String>
    val index: Int

    fun command(
        cmd: String,
        pos: Long? = null,
    )

    fun play(
        queue: List<String>,
        index: Int,
        music: Boolean,
    )

    fun setQueue(ids: List<String>)

    fun release()
}

data class Followed(
    val playing: Boolean,
    val positionMs: Long,
    val atMs: Long,
)

object PlaybackTarget {
    @Volatile
    var remote: RemotePlayer? = null

    val followed: MutableStateFlow<Followed?> = MutableStateFlow(null)

    private val actingHere = ThreadLocal<Boolean>()

    inline fun <T> here(block: () -> T): T {
        val prev = getActingHere()
        setActingHere(true)
        return try {
            block()
        } finally {
            setActingHere(prev)
        }
    }

    @PublishedApi
    internal fun getActingHere(): Boolean = actingHere.get() == true

    @PublishedApi
    internal fun setActingHere(value: Boolean) {
        actingHere.set(value)
    }
}
