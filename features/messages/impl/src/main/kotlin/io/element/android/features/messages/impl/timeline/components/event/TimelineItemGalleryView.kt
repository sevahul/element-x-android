/*
 * Copyright (c) 2026 Element Creations Ltd.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.messages.impl.timeline.components.event

import io.element.android.libraries.preferences.api.store.PhotoGroupDisplay
import io.element.android.features.messages.impl.timeline.LocalTimelineEventRendererConfig
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import io.element.android.compound.theme.ElementTheme
import io.element.android.compound.tokens.generated.CompoundIcons
import io.element.android.features.messages.impl.timeline.model.event.GalleryItem
import io.element.android.features.messages.impl.timeline.model.event.TimelineItemGalleryContent
import io.element.android.libraries.designsystem.components.blurhash.blurHashBackground
import io.element.android.libraries.designsystem.preview.ElementPreview
import io.element.android.libraries.designsystem.preview.PreviewsDayNight
import io.element.android.libraries.designsystem.theme.components.Icon
import io.element.android.libraries.matrix.api.core.EventId
import io.element.android.libraries.matrix.ui.media.contentvalidation.ContentValidationValue
import io.element.android.libraries.matrix.ui.media.contentvalidation.collectMediaState
import io.element.android.libraries.matrix.ui.media.contentvalidation.rememberEventContentValidationState
import io.element.android.libraries.ui.utils.time.formatShort

// Telegram albums hold up to 10 items: show them all, like Telegram does.
private const val MAX_TILES = 10
// A collapsed group shows this many tiles, the last one with how many more there are.
private const val COLLAPSED_TILES = 4
private val GRID_SPACING = 2.dp
private val GROUP_CORNER_RADIUS = 6.dp

// Items are laid out in rows of up to 3, the shorter row first, like Telegram's albums.
private const val MAX_ROW_SIZE = 3

// Keeps very wide or tall items from making a row a sliver or taller than the screen.
private const val MIN_ITEM_ASPECT_RATIO = 0.6f
private const val MAX_ITEM_ASPECT_RATIO = 2.5f
private const val MIN_ROW_ASPECT_RATIO = 0.9f

@Composable
fun TimelineItemGalleryView(
    eventId: EventId?,
    content: TimelineItemGalleryContent,
    onGalleryItemClick: (Int) -> Unit,
    onLongClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val totalItems = content.items.size
    val display = LocalTimelineEventRendererConfig.current.photoGroupDisplay
    val isCollapsed = totalItems > COLLAPSED_TILES && when (display) {
        PhotoGroupDisplay.Auto -> totalItems > MAX_TILES
        PhotoGroupDisplay.Gallery -> false
        PhotoGroupDisplay.Collapsed -> true
    }
    if (isCollapsed) {
        CollapsedGalleryView(eventId, content, onGalleryItemClick, onLongClick, modifier)
        return
    }
    val shownItems = minOf(totalItems, MAX_TILES)
    val overflowCount = totalItems - shownItems
    val rows = remember(shownItems) { galleryRows(shownItems) }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(GROUP_CORNER_RADIUS)),
        verticalArrangement = Arrangement.spacedBy(GRID_SPACING),
    ) {
        rows.forEach { row ->
            val aspectRatios = row.map { content.items[it].aspectRatio() }
            // A row as wide as the bubble, as tall as its items need to keep their shapes.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(aspectRatios.sum().coerceAtLeast(MIN_ROW_ASPECT_RATIO)),
                horizontalArrangement = Arrangement.spacedBy(GRID_SPACING),
            ) {
                row.forEachIndexed { indexInRow, itemIndex ->
                    val isOverflowItem = overflowCount > 0 && itemIndex == shownItems - 1
                    GalleryItemCell(
                        eventId = eventId,
                        item = content.items[itemIndex],
                        isLast = isOverflowItem,
                        remainingCount = if (isOverflowItem) overflowCount else 0,
                        onClick = { onGalleryItemClick(itemIndex) },
                        onLongClick = onLongClick,
                        modifier = Modifier
                            .weight(aspectRatios[indexInRow])
                            .fillMaxHeight(),
                    )
                }
            }
        }
    }
}

/**
 * Many photos sent together, collapsed like WhatsApp does: the first four as squares, the fourth with how many more
 * there are, which opens them all.
 */
@Composable
private fun CollapsedGalleryView(
    eventId: EventId?,
    content: TimelineItemGalleryContent,
    onGalleryItemClick: (Int) -> Unit,
    onLongClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val remaining = content.items.size - (COLLAPSED_TILES - 1)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(GROUP_CORNER_RADIUS)),
        verticalArrangement = Arrangement.spacedBy(GRID_SPACING),
    ) {
        listOf(listOf(0, 1), listOf(2, 3)).forEach { row ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(2f),
                horizontalArrangement = Arrangement.spacedBy(GRID_SPACING),
            ) {
                row.forEach { itemIndex ->
                    val isLast = itemIndex == COLLAPSED_TILES - 1
                    GalleryItemCell(
                        eventId = eventId,
                        item = content.items[itemIndex],
                        isLast = isLast,
                        remainingCount = if (isLast) remaining else 0,
                        onClick = { onGalleryItemClick(itemIndex) },
                        onLongClick = onLongClick,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                }
            }
        }
    }
}

/** Splits the items into rows of [MAX_ROW_SIZE], with the remainder as a first row: 4 items are 1 + 3, 5 are 2 + 3. */
private fun galleryRows(count: Int): List<List<Int>> {
    val firstRowSize = count % MAX_ROW_SIZE
    val rowSizes = listOfNotNull(firstRowSize.takeIf { it > 0 }) + List(count / MAX_ROW_SIZE) { MAX_ROW_SIZE }
    var next = 0
    return rowSizes.map { size -> List(size) { next++ } }
}

private fun GalleryItem.aspectRatio(): Float {
    val w = width ?: thumbnailWidth
    val h = height ?: thumbnailHeight
    val ratio = if (w != null && h != null && w > 0 && h > 0) w.toFloat() / h else 1f
    return ratio.coerceIn(MIN_ITEM_ASPECT_RATIO, MAX_ITEM_ASPECT_RATIO)
}

@Composable
private fun GalleryItemCell(
    eventId: EventId?,
    item: GalleryItem,
    isLast: Boolean,
    remainingCount: Int,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val eventContentValidationState = rememberEventContentValidationState(eventId, needsValidation = true)
    val thumbnailContentValidationState by eventContentValidationState.collectMediaState(item.thumbnailSource?.safeUrl)
    val mediaContentValidationState by eventContentValidationState.collectMediaState(item.mediaSource.safeUrl)

    val itemContentValidationState = remember(thumbnailContentValidationState, mediaContentValidationState) {
        if (thumbnailContentValidationState.isInvalid() || mediaContentValidationState.isInvalid()) {
            ContentValidationValue.Invalid
        } else if (thumbnailContentValidationState.hasUnrecoverableError() || mediaContentValidationState.hasUnrecoverableError()) {
            listOf(thumbnailContentValidationState, mediaContentValidationState).first { it is ContentValidationValue.UnrecoverableError }
        } else if (thumbnailContentValidationState.isLoading() || mediaContentValidationState.isLoading()) {
            ContentValidationValue.Loading
        } else {
            mediaContentValidationState
        }
    }

    Box(
        modifier = modifier
            .blurHashBackground(item.blurhash, alpha = 0.9f)
            .then(
                if (itemContentValidationState.isValid()) {
                    Modifier.combinedClickable(
                        onClick = onClick,
                        onLongClick = onLongClick,
                    )
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center,
    ) {
        AsyncImage(
            modifier = Modifier.fillMaxSize(),
            model = item.thumbnailMediaRequestData,
            contentScale = ContentScale.Crop,
            alignment = Alignment.Center,
            contentDescription = item.filename,
        )

        if (item.type == GalleryItem.Type.Video) {
            VideoOverlay(duration = item.duration)
        }

        if (itemContentValidationState.isLoading()) {
            CircularProgressIndicator()
        } else if (itemContentValidationState.hasError()) {
            Box(
                modifier = Modifier.fillMaxSize().background(ElementTheme.colors.bgCriticalSubtle)
            ) {
                Icon(
                    modifier = Modifier.align(Alignment.Center),
                    imageVector = CompoundIcons.Error(),
                    tint = ElementTheme.colors.iconCriticalPrimary,
                    contentDescription = null,
                )
            }
        } else if (isLast && remainingCount > 0) {
            RemainingCountOverlay(count = remainingCount)
        }
    }
}

@Composable
private fun VideoOverlay(duration: kotlin.time.Duration) {
    val gradientColor = ElementTheme.colors.bgCanvasDefault

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(80.dp)
                .align(Alignment.BottomCenter)
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(gradientColor.copy(alpha = 0f), gradientColor.copy(alpha = 1f))
                    )
                )
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = CompoundIcons.VideoCallSolid(),
                contentDescription = null,
                tint = ElementTheme.colors.textPrimary,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = duration.formatShort(),
                color = ElementTheme.colors.textPrimary,
                style = ElementTheme.typography.fontBodySmMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RemainingCountOverlay(count: Int) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ElementTheme.colors.bgSubtleTertiary.copy(alpha = 0.7f)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "+$count",
            color = Color.White,
            style = ElementTheme.typography.fontHeadingSmMedium,
        )
    }
}

@PreviewsDayNight
@Composable
internal fun TimelineItemGalleryViewPreview(
    @PreviewParameter(TimelineItemGalleryContentPreviewParam::class) content: TimelineItemGalleryContent,
) = ElementPreview {
    TimelineItemGalleryView(
        eventId = null,
        content = content,
        onGalleryItemClick = {},
        onLongClick = {},
    )
}
