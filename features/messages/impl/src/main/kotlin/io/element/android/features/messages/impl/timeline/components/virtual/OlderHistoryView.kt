/*
 * Copyright (c) 2026 Vsevolod Hulchuk.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.messages.impl.timeline.components.virtual

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.element.android.compound.theme.ElementTheme
import io.element.android.features.messages.impl.timeline.OlderHistoryState
import io.element.android.libraries.designsystem.theme.components.CircularProgressIndicator
import io.element.android.libraries.designsystem.theme.components.Text
import io.element.android.libraries.designsystem.theme.components.TextButton

/**
 * At the start of a bridged chat: whether older messages are being brought from its messenger, or that the whole chat
 * is there.
 */
@Composable
fun OlderHistoryView(
    network: String,
    state: OlderHistoryState?,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (state == null || state is OlderHistoryState.Loading) {
            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
        }
        Text(
            text = when (state) {
                null, is OlderHistoryState.Loading -> "Getting older messages from $network…"
                is OlderHistoryState.Done -> "This is the whole chat: there's nothing older on $network"
                is OlderHistoryState.Unsupported -> "Older messages of this chat can't be brought from $network"
                is OlderHistoryState.Failed -> "Couldn't get older messages from $network"
            },
            color = ElementTheme.colors.textSecondary,
            style = ElementTheme.typography.fontBodyMdRegular,
            textAlign = TextAlign.Center,
        )
        if (state is OlderHistoryState.Failed) {
            TextButton(text = "Try again", onClick = onRetry)
        }
    }
}
