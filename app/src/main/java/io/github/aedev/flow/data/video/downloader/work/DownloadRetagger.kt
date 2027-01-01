package io.github.aedev.flow.data.video.downloader.work

/** What one pass over older downloads did. */
data class RetagResult(
    val tagged: Int,
    val skipped: Int,
    /** Videos left for a later pass because their watch page did not load. */
    val deferred: Int = 0,
)
