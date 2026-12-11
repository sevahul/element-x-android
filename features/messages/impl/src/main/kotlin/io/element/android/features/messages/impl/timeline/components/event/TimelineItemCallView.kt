/*
 * Copyright (c) 2026 Vsevolod Hulchuk.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.messages.impl.timeline.components.event

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.element.android.compound.theme.ElementTheme
import io.element.android.compound.tokens.generated.CompoundIcons
import io.element.android.features.messages.impl.R
import io.element.android.features.messages.impl.timeline.model.event.BridgedCall
import io.element.android.libraries.designsystem.theme.components.Icon
import io.element.android.libraries.designsystem.theme.components.Text

/** A call made on Telegram, like Telegram shows it: what happened to it, which way it went and how long it lasted. */
@Composable
internal fun TimelineItemCallView(
    call: BridgedCall,
    modifier: Modifier = Modifier,
) {
    val isFailed = call.outcome == BridgedCall.Outcome.Missed || call.outcome == BridgedCall.Outcome.Declined
    val accent = when {
        isFailed -> ElementTheme.colors.iconCriticalPrimary
        call.outcome == BridgedCall.Outcome.Ringing -> ElementTheme.colors.iconAccentPrimary
        else -> ElementTheme.colors.iconSuccessPrimary
    }
    Row(
        modifier = modifier.padding(end = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(accent.copy(alpha = 0.15f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = when {
                    call.isVideo && isFailed -> CompoundIcons.VideoCallDeclinedSolid()
                    call.isVideo -> CompoundIcons.VideoCallSolid()
                    isFailed -> CompoundIcons.VoiceCallDeclinedSolid()
                    else -> CompoundIcons.VoiceCallSolid()
                },
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp),
            )
        }
        Column {
            Text(
                text = stringResource(call.titleRes()),
                style = ElementTheme.typography.fontBodyLgMedium,
                color = ElementTheme.colors.textPrimary,
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                // Telegram's arrows: up and away for a call the user made, down and in for one they received.
                Text(
                    text = if (call.isOutgoing) "↗" else "↙",
                    style = ElementTheme.typography.fontBodySmMedium,
                    color = accent,
                )
                if (call.outcome == BridgedCall.Outcome.Ringing) {
                    Text(
                        text = "WhatsApp",
                        style = ElementTheme.typography.fontBodySmRegular,
                        color = ElementTheme.colors.textSecondary,
                    )
                }
                if (call.duration != null) {
                    Text(
                        text = call.duration,
                        style = ElementTheme.typography.fontBodySmRegular,
                        color = ElementTheme.colors.textSecondary,
                    )
                }
            }
        }
    }
}

private fun BridgedCall.titleRes(): Int = when (outcome) {
    BridgedCall.Outcome.Ended -> when {
        isVideo && isOutgoing -> R.string.screen_room_timeline_video_call_outgoing
        isVideo -> R.string.screen_room_timeline_video_call_incoming
        isOutgoing -> R.string.screen_room_timeline_call_outgoing
        else -> R.string.screen_room_timeline_call_incoming
    }
    // A call the other person didn't pick up was cancelled by the user who made it.
    BridgedCall.Outcome.Missed -> when {
        isVideo && isOutgoing -> R.string.screen_room_timeline_video_call_cancelled
        isVideo -> R.string.screen_room_timeline_video_call_missed
        isOutgoing -> R.string.screen_room_timeline_call_cancelled
        else -> R.string.screen_room_timeline_call_missed
    }
    BridgedCall.Outcome.Declined -> if (isVideo) R.string.screen_room_timeline_video_call_declined else R.string.screen_room_timeline_call_declined
    BridgedCall.Outcome.Ringing -> if (isVideo) R.string.screen_room_timeline_video_call_incoming else R.string.screen_room_timeline_call_incoming
}
