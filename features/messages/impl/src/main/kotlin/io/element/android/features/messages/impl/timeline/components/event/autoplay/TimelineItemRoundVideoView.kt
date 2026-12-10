/*
 * Copyright (c) 2026 Vsevolod Hulchuk.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.messages.impl.timeline.components.event.autoplay

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import io.element.android.compound.theme.ElementTheme
import io.element.android.compound.tokens.generated.CompoundIcons
import io.element.android.features.messages.impl.timeline.model.event.TimelineItemVideoContent
import io.element.android.libraries.designsystem.theme.components.Icon
import io.element.android.libraries.designsystem.theme.components.Text
import io.element.android.libraries.matrixmedia.api.MediaRequestData
import io.element.android.libraries.ui.strings.CommonStrings
import kotlin.time.Duration

/** The diameter of a video message in the timeline, close to Telegram's. */
private val ROUND_VIDEO_SIZE = 220.dp

/**
 * A Telegram video message ("circle"): it plays muted in a loop, and a tap plays it from the start with sound,
 * with the progress drawn around the circle.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun TimelineItemRoundVideoView(
    content: TimelineItemVideoContent,
    state: AutoplayVideoState,
    onLongClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    var withSound by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    Box(
        modifier = modifier
            .size(ROUND_VIDEO_SIZE)
            .clip(CircleShape)
            .combinedClickable(
                onClick = {
                    withSound = !withSound
                    progress = 0f
                },
                onLongClick = onLongClick,
            ),
    ) {
        AsyncImage(
            model = MediaRequestData(content.thumbnailSource, MediaRequestData.Kind.Content),
            contentDescription = stringResource(CommonStrings.common_video),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .background(ElementTheme.colors.bgSubtleSecondary),
        )
        state.localPath?.let { path ->
            AutoplayVideoPlayer(
                path = path,
                withSound = withSound,
                onEnded = { withSound = false },
                onProgress = { progress = it },
                modifier = Modifier.fillMaxSize(),
            )
        }
        if (withSound) {
            val ringColor = Color.White
            Canvas(modifier = Modifier.fillMaxSize().padding(3.dp)) {
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }
        DurationChip(
            duration = content.duration,
            withSound = withSound,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 14.dp),
        )
    }
}

@Composable
private fun DurationChip(
    duration: Duration,
    withSound: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .background(Color.Black.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = duration.toComponents { minutes, seconds, _ -> "%d:%02d".format(minutes, seconds) },
            style = ElementTheme.typography.fontBodyXsMedium,
            color = Color.White,
        )
        if (!withSound) {
            Icon(
                imageVector = CompoundIcons.VolumeOffSolid(),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier
                    .padding(start = 4.dp)
                    .size(12.dp),
            )
        }
    }
}
