package io.github.aedev.flow.data.contentfilter.aislist

import io.github.aedev.flow.data.model.Video

/** Exact Flow-Tube/Flow AiVerdict enum from AiListMatcher.kt. */
enum class AiVerdict { NONE, WARN, BLOCK }

/** Exact Flow-Tube/Flow AiListSets from AiListMatcher.kt. */
internal class AiListSets(
    val ids: Set<String> = emptySet(),
    val handles: Set<String> = emptySet(),
) {
    val isEmpty: Boolean get() = ids.isEmpty() && handles.isEmpty()

    companion object {
        val EMPTY = AiListSets()
    }
}

/**
 * Exact Flow-Tube/Flow AiListMatcher contract for FlowNeuroEngine and FeedExclusions.
 * MusicTrack / MusicPlaylist / ArtistDetails overloads attach in Part 7.
 */
class AiListMatcher internal constructor(
    private val blockEnabled: Boolean,
    private val warnEnabled: Boolean,
    private val block: AiListSets,
    private val warn: AiListSets,
    private val exemptChannelIds: Set<String>,
    private val exemptHandles: Set<String>,
) {
    val isActive: Boolean get() = (blockEnabled && !block.isEmpty) || (warnEnabled && !warn.isEmpty)

    fun learn(
        channelId: String?,
        handle: String?,
    ) = Unit

    fun blocks(video: Video): Boolean = blocksChannel(video.channelId, video.channelName, video.channelHandle)

    fun blocksChannel(
        channelId: String?,
        channelName: String?,
        channelHandle: String? = null,
    ): Boolean = isActive && verdict(channelId, channelHandle) == AiVerdict.BLOCK

    fun verdict(
        channelId: String?,
        channelHandle: String?,
    ): AiVerdict {
        if (!isActive) return AiVerdict.NONE
        val id = channelId?.takeIf { it.isChannelId() }
        val handle = channelHandle?.let(AiHandle::normalize)
        if ((id != null && id in exemptChannelIds) || (handle != null && handle in exemptHandles)) {
            return AiVerdict.NONE
        }
        if (blockEnabled && ((id != null && id in block.ids) || (handle != null && handle in block.handles))) {
            return AiVerdict.BLOCK
        }
        if (warnEnabled && ((id != null && id in warn.ids) || (handle != null && handle in warn.handles))) {
            return AiVerdict.WARN
        }
        return AiVerdict.NONE
    }

    companion object {
        val NONE =
            AiListMatcher(
                blockEnabled = false,
                warnEnabled = false,
                block = AiListSets.EMPTY,
                warn = AiListSets.EMPTY,
                exemptChannelIds = emptySet(),
                exemptHandles = emptySet(),
            )

        private const val CHANNEL_ID_LENGTH = 24
        private fun String.isChannelId(): Boolean = length == CHANNEL_ID_LENGTH && startsWith("UC")
    }
}
