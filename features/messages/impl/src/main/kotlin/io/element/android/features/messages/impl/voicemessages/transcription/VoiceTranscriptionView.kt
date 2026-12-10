/*
 * Copyright (c) 2026 Vsevolod Hulchuk.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.messages.impl.voicemessages.transcription

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.element.android.compound.theme.ElementTheme
import io.element.android.features.messages.impl.R
import io.element.android.libraries.designsystem.theme.components.Text

/** The text of a voice message, under its waveform, like Telegram's transcriptions. */
@Composable
internal fun VoiceTranscriptionView(
    transcription: Transcription,
    modifier: Modifier = Modifier,
) {
    val (text, color) = when (transcription) {
        Transcription.Loading -> stringResource(R.string.screen_room_timeline_transcribing) to ElementTheme.colors.textSecondary
        is Transcription.Done -> if (transcription.text.isBlank()) {
            stringResource(R.string.screen_room_timeline_transcription_empty) to ElementTheme.colors.textSecondary
        } else {
            transcription.text to ElementTheme.colors.textPrimary
        }
        is Transcription.Failed -> stringResource(R.string.screen_room_timeline_transcription_failed) + "\n" + transcription.reason to
            ElementTheme.colors.textCriticalPrimary
    }
    Text(
        text = text,
        style = ElementTheme.typography.fontBodyMdRegular,
        color = color,
        modifier = modifier
            .padding(top = 6.dp)
            .widthIn(max = 280.dp),
    )
}
