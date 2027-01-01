package io.github.aedev.flow.data.profile

/** What a new profile can copy from the running one. */
enum class SlicePart {
    /** Theme, playback and app preferences. Device settings are shared already. */
    SETTINGS,

    /** Channels and channel groups. */
    SUBSCRIPTIONS,

    /** What the video and music engines learned, with blocked and preferred topics, blocked channels and favourite artists. */
    RECOMMENDATIONS,
}
