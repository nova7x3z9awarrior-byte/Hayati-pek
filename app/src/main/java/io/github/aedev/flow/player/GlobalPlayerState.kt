package io.github.aedev.flow.player

import io.github.aedev.flow.data.model.Video
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Minimal Part 2 compatibility bridge matching the `GlobalPlayerState` and `EnhancedPlayerManager`
 * surface required by `sync2/live/` and `sync2/changes/LocalChanges.kt`.
 */
data class VideoPlayerUiState(
    val currentVideoId: String? = null,
    val isPlaying: Boolean = false,
    val playWhenReady: Boolean = false,
    val hasEnded: Boolean = false,
    val isPrepared: Boolean = false,
    val position: Long = 0L,
    val duration: Long = 0L,
)

object GlobalPlayerState {
    private val _playerState = MutableStateFlow(VideoPlayerUiState())
    val playerState: StateFlow<VideoPlayerUiState> = _playerState.asStateFlow()

    private val _currentVideo = MutableStateFlow<Video?>(null)
    val currentVideo: StateFlow<Video?> = _currentVideo.asStateFlow()

    val isMiniPlayerVisible: MutableStateFlow<Boolean> = MutableStateFlow(false)

    fun hideMiniPlayer() {
        isMiniPlayerVisible.value = false
        _playerState.value = _playerState.value.copy(isPlaying = false)
    }
}

class EnhancedPlayerManager private constructor() {
    val queueVideos: MutableStateFlow<List<Video>> = MutableStateFlow(emptyList())
    val currentQueueIndexState: MutableStateFlow<Int> = MutableStateFlow(0)

    private val _seekEvent = MutableSharedFlow<Long>(extraBufferCapacity = 1)
    val seekEvent: SharedFlow<Long> = _seekEvent.asSharedFlow()

    fun getCurrentPosition(): Long = GlobalPlayerState.playerState.value.position

    fun getDuration(): Long = GlobalPlayerState.playerState.value.duration

    fun play() = Unit

    fun pause() = Unit

    fun playNext() = Unit

    fun playPrevious() = Unit

    fun seekTo(positionMs: Long) {
        _seekEvent.tryEmit(positionMs)
    }

    fun setQueue(
        videos: List<Video>,
        startIndex: Int = 0,
        startPlayback: Boolean = true,
    ) {
        queueVideos.value = videos
        currentQueueIndexState.value = startIndex.coerceIn(0, (videos.size - 1).coerceAtLeast(0))
        if (startPlayback && videos.isNotEmpty()) {
            play()
        }
    }

    fun stop() {
        pause()
        queueVideos.value = emptyList()
        currentQueueIndexState.value = 0
    }

    companion object {
        @Volatile
        private var instance: EnhancedPlayerManager? = null

        fun getInstance(): EnhancedPlayerManager =
            instance ?: synchronized(this) {
                instance ?: EnhancedPlayerManager().also { instance = it }
            }
    }
}
