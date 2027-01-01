package io.github.aedev.flow.widget.onrepeat

import androidx.glance.appwidget.GlanceAppWidget
import io.github.aedev.flow.data.music.model.MusicTrack
import io.github.aedev.flow.widget.core.refresh.WidgetContentKey
import io.github.aedev.flow.widget.core.refresh.WidgetContentSource

/** The Music page's On Repeat shelf. A finished listen requests a refresh via WidgetContentSync. */
class OnRepeatSource(
    private val tracksProvider: suspend () -> List<MusicTrack> = { emptyList() },
) : WidgetContentSource {
    override val key = WidgetContentKey.ON_REPEAT
    override val widget: GlanceAppWidget get() = OnRepeatWidget()

    suspend fun tracks(): List<MusicTrack> = tracksProvider().take(MAX_ITEMS)

    override suspend fun signature(): String = tracks().joinToString(",") { it.videoId }

    companion object {
        const val MAX_ITEMS = 8
    }
}
