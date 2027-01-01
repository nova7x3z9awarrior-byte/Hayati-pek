package io.github.aedev.flow.widget.downloads

import androidx.glance.appwidget.GlanceAppWidget
import io.github.aedev.flow.data.local.dao.DownloadDao
import io.github.aedev.flow.data.local.entity.DownloadItemStatus
import io.github.aedev.flow.data.local.entity.DownloadWithItems
import io.github.aedev.flow.data.video.downloader.tags.DownloadKind
import io.github.aedev.flow.widget.core.refresh.WidgetContentKey
import io.github.aedev.flow.widget.core.refresh.WidgetContentSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** One finished download as the widget draws it. */
data class WidgetDownload(
    val id: String,
    val title: String,
    val subtitle: String,
    val thumbnailUrl: String,
    val durationSeconds: Long,
    val isMusic: Boolean,
    val downloadedAt: Long,
)

data class WidgetDownloads(
    val items: List<WidgetDownload>,
    val inProgress: Int,
)

/**
 * Reads completed and in-progress downloads directly from [DownloadDao] on deviceDatabase.
 */
class DownloadsSource(
    private val downloadDao: DownloadDao,
) : WidgetContentSource {
    override val key = WidgetContentKey.DOWNLOADS
    override val widget: GlanceAppWidget get() = DownloadsWidget()

    suspend fun load(): WidgetDownloads {
        val all = downloadDao.getAllDownloadsWithItems().first()
        val completed =
            all
                .filter { it.overallStatus == DownloadItemStatus.COMPLETED }
                .map { entry ->
                    val d = entry.download
                    WidgetDownload(
                        id = d.videoId,
                        title = d.title,
                        subtitle = d.uploader,
                        thumbnailUrl = d.thumbnailPath?.takeIf { it.isNotBlank() } ?: d.thumbnailUrl,
                        durationSeconds = d.duration,
                        isMusic = d.kind == DownloadKind.MUSIC || entry.isAudioOnly,
                        downloadedAt = d.createdAt,
                    )
                }
                .sortedByDescending { it.downloadedAt }
                .distinctBy { it.id }
                .take(MAX_ITEMS)
        return WidgetDownloads(completed, inProgressCount(all))
    }

    // Rows are written on every progress tick; only a finished, removed or started download counts.
    override fun changes(): Flow<Unit> =
        downloadDao
            .getAllDownloadsWithItems()
            .map { downloads ->
                val finished = downloads.filter { it.overallStatus == DownloadItemStatus.COMPLETED }.map { it.download.videoId }
                finished.sorted() to inProgressCount(downloads)
            }.distinctUntilChanged()
            .map { }

    override suspend fun signature(): String =
        load().let { downloads -> downloads.items.joinToString(",") { it.id } + "|" + downloads.inProgress }

    companion object {
        const val MAX_ITEMS = 8

        internal fun inProgressCount(downloads: List<DownloadWithItems>): Int =
            downloads.count {
                it.overallStatus == DownloadItemStatus.DOWNLOADING ||
                    it.overallStatus == DownloadItemStatus.PENDING ||
                    it.overallStatus == DownloadItemStatus.PAUSED
            }
    }
}
