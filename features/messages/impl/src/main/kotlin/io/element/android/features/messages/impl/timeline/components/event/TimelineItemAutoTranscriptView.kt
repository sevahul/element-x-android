/*
 * Copyright (c) 2026 Vsevolod Hulchuk.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.messages.impl.timeline.components.event

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import io.element.android.compound.theme.ElementTheme
import io.element.android.compound.tokens.generated.CompoundIcons
import io.element.android.libraries.designsystem.theme.components.Icon
import io.element.android.libraries.designsystem.theme.components.Text

/** What a voice message's text sent along with it starts with (Settings → "Send voice messages with text"). */
internal const val AUTO_TRANSCRIPT_PREFIX = "Auto-transcription:"

/** The text of an auto-transcription message, without its prefix, or null for any other message. */
internal fun autoTranscriptText(body: String): String? =
    body.takeIf { it.startsWith(AUTO_TRANSCRIPT_PREFIX) }?.removePrefix(AUTO_TRANSCRIPT_PREFIX)?.trim()

private const val COLLAPSED_LINES = 2

/**
 * The text of a voice message sent along with it: labelled as machine-made and folded to a couple of lines, as it
 * repeats the voice message, until "Show more" unfolds it.
 */
@Composable
internal fun TimelineItemAutoTranscriptView(
    text: String,
    modifier: Modifier = Modifier,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var overflows by rememberSaveable { mutableStateOf(false) }
    Column(modifier = modifier.widthIn(max = 320.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(
                imageVector = CompoundIcons.MicOn(),
                contentDescription = null,
                tint = ElementTheme.colors.iconSecondary,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = "Auto-transcription",
                style = ElementTheme.typography.fontBodyXsMedium,
                color = ElementTheme.colors.textSecondary,
            )
        }
        Text(
            text = text,
            style = ElementTheme.typography.fontBodyMdRegular,
            color = ElementTheme.colors.textPrimary,
            maxLines = if (expanded) Int.MAX_VALUE else COLLAPSED_LINES,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { if (!expanded) overflows = it.hasVisualOverflow },
        )
        if (overflows || expanded) {
            // A link, so the message keeps its long press for the actions menu.
            val linkStyles = TextLinkStyles(style = SpanStyle(color = ElementTheme.colors.textActionAccent))
            Text(
                text = buildAnnotatedString {
                    withLink(LinkAnnotation.Clickable(tag = "toggle", styles = linkStyles) { expanded = !expanded }) {
                        append(if (expanded) "Show less" else "Show more")
                    }
                },
                style = ElementTheme.typography.fontBodySmMedium,
            )
        }
    }
}
