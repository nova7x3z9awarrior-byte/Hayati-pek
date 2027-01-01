package io.github.aedev.flow.player.stream.instance

/** What YouTube's failure to give a video says about asking somebody else for it. */
internal enum class YouTubeFailure {
    /** This network or visitor was refused, or nobody answered, so the next video would fail the same way. */
    NETWORK,
    /** This video is refused to this viewer, which a server elsewhere may not be. */
    VIDEO,
    /** The video is gone, or has to be paid for: an instance has nothing to give either. */
    FINAL,
}
