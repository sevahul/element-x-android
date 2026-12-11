/*
 * Copyright (c) 2026 Vsevolod Hulchuk.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.messages.impl.timeline.components.event

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.element.android.compound.theme.ElementTheme
import io.element.android.compound.tokens.generated.CompoundIcons
import io.element.android.features.messages.impl.R
import io.element.android.features.messages.impl.timeline.model.event.BridgedMediaFailure
import io.element.android.libraries.designsystem.preview.ElementPreview
import io.element.android.libraries.designsystem.preview.PreviewsDayNight
import io.element.android.libraries.designsystem.theme.components.Icon
import io.element.android.libraries.designsystem.theme.components.Text
import io.element.android.libraries.ui.common.layout.ContentAvoidingLayout
import io.element.android.libraries.ui.common.layout.ContentAvoidingLayoutData
import io.element.android.libraries.ui.strings.CommonStrings

/**
 * Media a bridge couldn't bring over: a small outlined badge saying what it was, and below it the caption, as a message.
 */
@Composable
fun TimelineItemNotBridgedView(
    failure: BridgedMediaFailure,
    modifier: Modifier = Modifier,
    onContentLayoutChange: (ContentAvoidingLayoutData) -> Unit = {},
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        val shape = RoundedCornerShape(8.dp)
        Row(
            modifier = Modifier
                .border(1.dp, ElementTheme.colors.borderInteractiveSecondary, shape)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = when (failure.kind) {
                    BridgedMediaFailure.Kind.Image, BridgedMediaFailure.Kind.Sticker -> CompoundIcons.Image()
                    BridgedMediaFailure.Kind.Video -> CompoundIcons.VideoCall()
                    BridgedMediaFailure.Kind.Voice, BridgedMediaFailure.Kind.Audio -> CompoundIcons.Audio()
                    BridgedMediaFailure.Kind.File, BridgedMediaFailure.Kind.Media -> CompoundIcons.Attachment()
                },
                contentDescription = null,
                tint = ElementTheme.colors.iconSecondary,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = stringResource(
                    if (failure.isPending) R.string.screen_room_timeline_media_requested else R.string.screen_room_timeline_media_not_bridged,
                    stringResource(failure.kind.titleRes()),
                ),
                style = ElementTheme.typography.fontBodySmRegular,
                color = ElementTheme.colors.textSecondary,
                onTextLayout = if (failure.caption == null) {
                    ContentAvoidingLayout.measureLastTextLine(onContentLayoutChange = onContentLayoutChange, extraWidth = 16.dp + 6.dp + 16.dp)
                } else {
                    {}
                },
            )
        }
        if (failure.caption != null) {
            Text(
                text = failure.caption,
                style = ElementTheme.typography.fontBodyLgRegular,
                color = ElementTheme.colors.textPrimary,
                onTextLayout = ContentAvoidingLayout.measureLastTextLine(onContentLayoutChange = onContentLayoutChange),
            )
        }
    }
}

private fun BridgedMediaFailure.Kind.titleRes(): Int = when (this) {
    BridgedMediaFailure.Kind.Image -> CommonStrings.common_image
    BridgedMediaFailure.Kind.Video -> CommonStrings.common_video
    BridgedMediaFailure.Kind.Sticker -> CommonStrings.common_sticker
    BridgedMediaFailure.Kind.Voice -> CommonStrings.common_voice_message
    BridgedMediaFailure.Kind.Audio -> CommonStrings.common_audio
    BridgedMediaFailure.Kind.File -> CommonStrings.common_file
    BridgedMediaFailure.Kind.Media -> R.string.screen_room_timeline_media
}

@PreviewsDayNight
@Composable
internal fun TimelineItemNotBridgedViewPreview() = ElementPreview {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        TimelineItemNotBridgedView(BridgedMediaFailure(BridgedMediaFailure.Kind.Image, isPending = false, caption = null))
        TimelineItemNotBridgedView(BridgedMediaFailure(BridgedMediaFailure.Kind.Video, isPending = false, caption = "The campfire at night"))
        TimelineItemNotBridgedView(BridgedMediaFailure(BridgedMediaFailure.Kind.Voice, isPending = true, caption = null))
    }
}
