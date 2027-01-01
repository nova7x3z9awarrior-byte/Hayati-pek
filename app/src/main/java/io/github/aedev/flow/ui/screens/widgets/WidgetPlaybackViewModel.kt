package io.github.aedev.flow.ui.screens.widgets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import io.github.aedev.flow.data.local.PlaylistRepository
import io.github.aedev.flow.data.local.entity.PlaylistEntity
import io.github.aedev.flow.data.model.Video
import kotlinx.coroutines.flow.first

/** Reads what a widget asked to play. It loads nothing until asked, so a route can own one freely. */
class WidgetPlaybackViewModel(
    private val playlists: PlaylistRepository,
) : ViewModel() {
    suspend fun playlist(id: String): Pair<PlaylistEntity?, List<Video>> =
        playlists.getPlaylistEntity(id) to playlists.getPlaylistVideosFlow(id).first()

    companion object {
        fun factory(playlists: PlaylistRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    WidgetPlaybackViewModel(playlists) as T
            }
    }
}
