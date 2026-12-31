package io.github.aedev.flow.ui.components.shared

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val RowHorizontalPadding = 20.dp
private val GroupedRowHorizontalPadding = 16.dp
private val GroupHorizontalPadding = 12.dp
private val SelectionRowVerticalPadding = 8.dp
private val NavRowVerticalPadding = 6.dp
private val SwitchRowVerticalPadding = 2.dp
private val RowLeadingIconSize = 22.dp
private val NavRowTrailingIconSize = 20.dp
private val NavRowTrailingSpacing = 2.dp
private val SegmentedGap = 2.dp
private val OuterCorner = 16.dp
private val InnerCorner = 4.dp
private val SectionHeaderPadding =
    PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 4.dp)

private const val DISABLED_CONTENT_ALPHA = 0.4f

@Composable
fun FlowSelectionRow(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    leadingIcon: ImageVector? = null,
    showSelectedContainer: Boolean = true,
    enabled: Boolean = true,
    shape: Shape = RectangleShape,
) {
    val container = rowContainerColor(shape, selected, showSelectedContainer)
    Surface(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(shape)
                .selectable(
                    selected = selected,
                    enabled = enabled,
                    role = Role.RadioButton,
                    onClick = onClick,
                ).alpha(if (enabled) 1f else DISABLED_CONTENT_ALPHA),
        shape = shape,
        color = container,
    ) {
        ListItem(
            headlineContent = { Text(text = title) },
            supportingContent = rowSupportingContent(supportingText),
            leadingContent = rowLeadingContent(leadingIcon, null),
            trailingContent =
                if (selected) {
                    { Icon(imageVector = Icons.Filled.Check, contentDescription = null) }
                } else {
                    null
                },
            colors = rowColors(container = container, selected = selected, showSelectedContainer = showSelectedContainer),
            modifier = Modifier.padding(rowPadding(shape, SelectionRowVerticalPadding)),
        )
    }
}

@Composable
fun FlowNavRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    leadingIcon: ImageVector? = null,
    leadingPainter: Painter? = null,
    trailingText: String? = null,
    showChevron: Boolean = true,
    enabled: Boolean = true,
    selected: Boolean = false,
    shape: Shape = RectangleShape,
    leadingContent: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    destructive: Boolean = false,
    stateDescription: String? = null,
    supportingContent: (@Composable () -> Unit)? = null,
    titleBadge: Boolean = false,
) {
    val trailing: (@Composable () -> Unit)? =
        if (trailingContent != null) {
            trailingContent
        } else if (showChevron || !trailingText.isNullOrBlank()) {
            {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!trailingText.isNullOrBlank()) {
                        Text(
                            text = trailingText,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    if (showChevron) {
                        if (!trailingText.isNullOrBlank()) Spacer(Modifier.width(NavRowTrailingSpacing))
                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = null,
                            modifier = Modifier.size(NavRowTrailingIconSize),
                        )
                    }
                }
            }
        } else {
            null
        }

    val container = rowContainerColor(shape, selected, showSelectedContainer = true)
    Surface(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(shape)
                .clickable(enabled = enabled, onClick = onClick)
                .then(if (stateDescription != null) Modifier.semantics { this.stateDescription = stateDescription } else Modifier)
                .alpha(if (enabled) 1f else DISABLED_CONTENT_ALPHA),
        shape = shape,
        color = container,
    ) {
        ListItem(
            headlineContent = { FlowBadgedTitle(title = title, badge = titleBadge) },
            supportingContent = supportingContent ?: rowSupportingContent(supportingText),
            leadingContent = leadingContent ?: rowLeadingContent(leadingIcon, leadingPainter),
            trailingContent = trailing,
            colors = rowColors(container = container, selected = selected, showSelectedContainer = true, destructive = destructive),
            modifier = Modifier.padding(rowPadding(shape, NavRowVerticalPadding)),
        )
    }
}

@Composable
fun FlowSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    leadingIcon: ImageVector? = null,
    leadingPainter: Painter? = null,
    enabled: Boolean = true,
    shape: Shape = RectangleShape,
    titleBadge: Boolean = false,
    leadingContent: (@Composable () -> Unit)? = null,
) {
    val container = rowContainerColor(shape, selected = false, showSelectedContainer = false)
    Surface(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(shape)
                .clickable(enabled = enabled) { onCheckedChange(!checked) }
                .semantics {
                    role = Role.Switch
                    toggleableState = ToggleableState(checked)
                }.alpha(if (enabled) 1f else DISABLED_CONTENT_ALPHA),
        shape = shape,
        color = container,
    ) {
        ListItem(
            headlineContent = { FlowBadgedTitle(title = title, badge = titleBadge) },
            supportingContent = rowSupportingContent(supportingText),
            leadingContent = leadingContent ?: rowLeadingContent(leadingIcon, leadingPainter),
            trailingContent = {
                FlowSwitch(
                    checked = checked,
                    enabled = enabled,
                    onCheckedChange = null,
                )
            },
            colors = rowColors(container = container, selected = false, showSelectedContainer = false),
            modifier = Modifier.padding(rowPadding(shape, SwitchRowVerticalPadding)),
        )
    }
}

@Composable
fun FlowSectionHeader(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(SectionHeaderPadding),
    )
}

private fun rowSupportingContent(supportingText: String?): (@Composable () -> Unit)? = supportingText?.let { text -> { Text(text = text) } }

private fun rowLeadingContent(
    leadingIcon: ImageVector?,
    leadingPainter: Painter?,
): (@Composable () -> Unit)? =
    when {
        leadingIcon != null -> {
            {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(RowLeadingIconSize),
                )
            }
        }

        leadingPainter != null -> {
            {
                Icon(
                    painter = leadingPainter,
                    contentDescription = null,
                    modifier = Modifier.size(RowLeadingIconSize),
                )
            }
        }

        else -> {
            null
        }
    }

@Composable
fun FlowRowGroup(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier.padding(horizontal = GroupHorizontalPadding),
        verticalArrangement = Arrangement.spacedBy(SegmentedGap),
        content = content,
    )
}

@Composable
fun flowRowGroupShape(
    index: Int,
    count: Int,
): Shape =
    when {
        count <= 1 -> RoundedCornerShape(OuterCorner)
        index == 0 -> RoundedCornerShape(topStart = OuterCorner, topEnd = OuterCorner, bottomStart = InnerCorner, bottomEnd = InnerCorner)
        index == count - 1 -> RoundedCornerShape(topStart = InnerCorner, topEnd = InnerCorner, bottomStart = OuterCorner, bottomEnd = OuterCorner)
        else -> RoundedCornerShape(InnerCorner)
    }

@Composable
private fun rowContainerColor(
    shape: Shape,
    selected: Boolean,
    showSelectedContainer: Boolean,
): Color =
    if (selected && showSelectedContainer) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        groupedContainerColor(shape)
    }

@Composable
private fun rowColors(
    container: Color,
    selected: Boolean,
    showSelectedContainer: Boolean,
    destructive: Boolean = false,
): ListItemColors {
    val colors = MaterialTheme.colorScheme
    val highlighted = selected && showSelectedContainer
    return ListItemDefaults.colors(
        containerColor = container,
        headlineColor =
            when {
                destructive -> colors.error
                highlighted -> colors.onSecondaryContainer
                else -> colors.onSurface
            },
        leadingIconColor =
            when {
                destructive -> colors.error
                highlighted -> colors.onSecondaryContainer
                else -> colors.onSurfaceVariant
            },
        trailingIconColor = if (highlighted) colors.onSecondaryContainer else colors.onSurfaceVariant,
        supportingColor = if (highlighted) colors.onSecondaryContainer else colors.onSurfaceVariant,
        disabledHeadlineColor = colors.onSurface.copy(alpha = DISABLED_CONTENT_ALPHA),
        disabledLeadingIconColor = colors.onSurfaceVariant.copy(alpha = DISABLED_CONTENT_ALPHA),
        disabledTrailingIconColor = colors.onSurfaceVariant.copy(alpha = DISABLED_CONTENT_ALPHA),
    )
}

@Composable
private fun groupedContainerColor(shape: Shape): Color =
    if (shape == RectangleShape) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerHigh

private fun rowHorizontalPadding(shape: Shape): Dp =
    if (shape == RectangleShape) 4.dp else 0.dp

private fun rowPadding(
    shape: Shape,
    vertical: Dp,
): PaddingValues = PaddingValues(horizontal = rowHorizontalPadding(shape), vertical = vertical)
