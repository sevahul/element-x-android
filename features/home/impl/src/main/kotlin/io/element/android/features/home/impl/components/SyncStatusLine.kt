/*
 * Copyright (c) 2026 Vsevolod Hulchuk.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.home.impl.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.element.android.compound.theme.ElementTheme
import io.element.android.features.home.impl.R
import io.element.android.features.home.impl.roomlist.SyncStatus
import io.element.android.libraries.designsystem.preview.ElementPreview
import io.element.android.libraries.designsystem.preview.PreviewsDayNight
import io.element.android.libraries.designsystem.theme.components.Text

/**
 * One line telling whether the room list is up to date, and when the last message arrived.
 */
@Composable
internal fun SyncStatusLine(
    status: SyncStatus,
    modifier: Modifier = Modifier,
) {
    val (dotColor, label) = when (status.kind) {
        SyncStatus.Kind.UpToDate -> ElementTheme.colors.iconSuccessPrimary to stringResource(R.string.screen_roomlist_sync_up_to_date)
        SyncStatus.Kind.Connecting -> ElementTheme.colors.iconAccentTertiary to stringResource(R.string.screen_roomlist_sync_connecting)
        SyncStatus.Kind.Offline -> ElementTheme.colors.iconCriticalPrimary to stringResource(R.string.screen_roomlist_sync_offline)
    }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(dotColor, CircleShape),
        )
        val text = if (status.lastMessage != null) {
            stringResource(R.string.screen_roomlist_sync_last_message, label, status.lastMessage)
        } else {
            label
        }
        Text(
            text = text,
            style = ElementTheme.typography.fontBodySmRegular,
            color = ElementTheme.colors.textSecondary,
            maxLines = 1,
        )
    }
}

@PreviewsDayNight
@Composable
internal fun SyncStatusLinePreview() = ElementPreview {
    SyncStatusLine(status = SyncStatus(kind = SyncStatus.Kind.UpToDate, lastMessage = "01:52"))
}
