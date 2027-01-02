package io.github.aedev.flow.player

import io.github.aedev.flow.data.music.model.MusicTrack
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Minimal Part 2 compatibility bridge matching the `EnhancedMusicPlayerManager` surface required
 * by `sync2/live/` and `sync2/changes/LocalChanges.kt`.
 */
data class MusicPlayerUiState(
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val position: Long = 0L,
    val duration: Long = 0L,
)

object EnhancedMusicPlayerManager {
    private val _playerState = MutableStateFlow(MusicPlayerUiState())
    val playerState: StateFlow<MusicPlayerUiState> = _playerState.asStateFlow()

    private val _currentTrack = MutableStateFlow<MusicTrack?>(null)
    val currentTrack: StateFlow<MusicTrack?> = _currentTrack.asStateFlow()

    private val _queue = MutableStateFlow<List<MusicTrack>>(emptyList())
    val queue: StateFlow<List<MusicTrack>> = _queue.asStateFlow()

    private val _seekEvent = MutableSharedFlow<Long>(extraBufferCapacity = 1)
    val seekEvent: SharedFlow<Long> = _seekEvent.asSharedFlow()

    fun playTrack(
        track: MusicTrack,
        source: String,
        queue: List<MusicTrack> = listOf(track),
        index: Int = 0,
        startPositionMs: Long = 0L,
    ) {
        _queue.value = queue
        _currentTrack.value = track
        _playerState.value = _playerState.value.copy(isPlaying = true, position = startPositionMs)
    }

    fun play() {
        _playerState.value = _playerState.value.copy(isPlaying = true)
    }

    fun pause() {
        _playerState.value = _playerState.value.copy(isPlaying = false)
    }

    fun playNext() = Unit

    fun playPrevious() = Unit

    fun seekTo(positionMs: Long) {
        _playerState.value = _playerState.value.copy(position = positionMs)
        _seekEvent.tryEmit(positionMs)
    }

    fun replaceQueue(tracks: List<MusicTrack>): Boolean {
        _queue.value = tracks
        return tracks.isNotEmpty()
    }

    fun fillDetails(details: Map<String, MusicTrack>) {
        if (details.isEmpty()) return
        _queue.value = _queue.value.map { details[it.videoId] ?: it }
        _currentTrack.value?.let { cur -> details[cur.videoId]?.let { _currentTrack.value = it } }
    }

    fun follow(
        tracks: List<MusicTrack>,
        index: Int,
        positionMs: Long,
        durationMs: Long,
    ) {
        _queue.value = tracks
        _currentTrack.value = tracks.getOrNull(index)
        _playerState.value = _playerState.value.copy(position = positionMs, duration = durationMs)
    }
}
