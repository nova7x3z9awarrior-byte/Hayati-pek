package io.github.aedev.flow.widget.core

import android.content.Context
import com.example.FlowApplication
import io.github.aedev.flow.widget.core.refresh.WidgetContentSync
import io.github.aedev.flow.widget.downloads.DownloadsSource
import io.github.aedev.flow.widget.onrepeat.OnRepeatSource
import io.github.aedev.flow.widget.playlist.PlaylistWidgetSource
import io.github.aedev.flow.widget.recent.RecentlyPlayedSource
import io.github.aedev.flow.widget.week.WeekSource

/**
 * Glance widgets cannot use constructor injection (the framework instantiates them),
 * so AppContainer singletons are reached through this entry point.
 */
interface WidgetEntryPoint {
    fun recentlyPlayedSource(): RecentlyPlayedSource

    fun downloadsSource(): DownloadsSource

    fun onRepeatSource(): OnRepeatSource

    fun playlistWidgetSource(): PlaylistWidgetSource

    fun weekSource(): WeekSource

    fun widgetContentSync(): WidgetContentSync
}

fun widgetEntryPoint(context: Context): WidgetEntryPoint =
    (context.applicationContext as FlowApplication).appContainer
