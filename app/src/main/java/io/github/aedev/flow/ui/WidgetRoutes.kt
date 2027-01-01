package io.github.aedev.flow.ui

import android.net.Uri

internal const val ON_REPEAT_SHUFFLE_ROUTE = "onRepeatShuffle"

internal fun musicPlayerRoute(
    videoId: String,
    playlistId: String? = null,
): String = "musicPlayer/${Uri.encode(videoId)}" + playlistId?.let { "?list=${Uri.encode(it)}" }.orEmpty()

internal fun musicCollectionRoute(collectionId: String): String? =
    collectionId.trim().takeIf(String::isNotEmpty)?.let { "musicPlaylist/${Uri.encode(it)}" }

internal fun widgetPlaylistRoute(
    playlistId: String,
    shuffle: Boolean,
    startVideoId: String? = null,
): String =
    "widgetPlaylist/${Uri.encode(playlistId)}?shuffle=$shuffle" +
        (startVideoId?.let { "&start=${Uri.encode(it)}" }.orEmpty())
