package io.github.aedev.flow.ui.components.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.R

private val AvatarSize = 48.dp

/**
 * A channel to subscribe to from a list: avatar, name, an optional line under it, and the compact
 * subscribe button with its bell. A channel known only by name gets a person glyph for its avatar.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MediaChannelSubscribeRow(
    name: String,
    thumbnailUrl: String?,
    supportingText: String?,
    subscribed: Boolean,
    notifying: Boolean,
    shape: Shape,
    onToggle: () -> Unit,
    onNotificationsChange: (Boolean) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    SegmentedListItem(
        shapes = ListItemDefaults.shapes(shape = shape),
        verticalAlignment = Alignment.CenterVertically,
        colors =
            ListItemDefaults.segmentedColors(
                containerColor = colors.surfaceContainerHigh,
                contentColor = colors.onSurface,
                supportingContentColor = colors.onSurfaceVariant,
            ),
        leadingContent = {
            val avatar =
                Modifier
                    .size(AvatarSize)
                    .clip(flowArtistShape())
                    .background(colors.surfaceContainerHighest)
            if (thumbnailUrl.isNullOrBlank()) {
                Box(avatar, contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Person, contentDescription = null, tint = colors.onSurfaceVariant)
                }
            } else {
                AsyncImage(
                    model = thumbnailUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = avatar,
                )
            }
        },
        supportingContent = supportingText?.let { text -> { Text(text) } },
        trailingContent = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (subscribed) {
                    val notifLabel = stringResource(R.string.notifications)
                    IconToggleButton(
                        checked = notifying,
                        onCheckedChange = onNotificationsChange,
                        modifier = Modifier.semantics { contentDescription = "$notifLabel: $name" },
                    ) {
                        Icon(
                            imageVector = if (notifying) Icons.Rounded.NotificationsActive else Icons.Outlined.Notifications,
                            contentDescription = null,
                        )
                    }
                }
                FilledTonalIconToggleButton(
                    checked = subscribed,
                    onCheckedChange = { onToggle() },
                    modifier = Modifier.semantics { contentDescription = name },
                ) {
                    Icon(
                        imageVector = if (subscribed) Icons.Rounded.Check else Icons.Rounded.Add,
                        contentDescription = null,
                    )
                }
            }
        },
    ) {
        Text(text = name, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
