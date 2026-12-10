/*
 * Copyright (c) 2026 Vsevolod Hulchuk.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.home.impl.inbox

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.element.android.compound.theme.ElementTheme
import io.element.android.features.home.impl.R
import io.element.android.libraries.designsystem.atomic.atoms.UnreadIndicatorAtom
import io.element.android.libraries.designsystem.preview.ElementPreview
import io.element.android.libraries.designsystem.preview.PreviewsDayNight
import io.element.android.libraries.designsystem.theme.components.Text
import kotlinx.collections.immutable.persistentListOf

/**
 * The inbox tabs above the room list, like the folder tabs in Telegram: one tap switches messenger,
 * and each tab shows how many of its chats are unread.
 */
@Composable
internal fun InboxTabs(
    state: InboxState,
    onSelectInbox: (Inbox) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp),
) {
    LazyRow(
        modifier = modifier,
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        items(state.inboxes, key = { it.inbox.key }) { summary ->
            InboxTab(
                summary = summary,
                isSelected = summary.inbox == state.selected,
                onClick = { onSelectInbox(summary.inbox) },
            )
        }
    }
}

@Composable
private fun InboxTab(
    summary: InboxSummary,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = summary.inbox.title(),
                style = ElementTheme.typography.fontBodyLgMedium,
                color = if (isSelected) ElementTheme.colors.textPrimary else ElementTheme.colors.textSecondary,
            )
            if (summary.unreadChats > 0) {
                UnreadIndicatorAtom(
                    count = summary.unreadChats.toLong(),
                    color = if (isSelected) ElementTheme.colors.iconAccentPrimary else ElementTheme.colors.iconQuaternary,
                )
            }
        }
        Box(
            modifier = Modifier
                .height(3.dp)
                .width(32.dp)
                .background(
                    color = if (isSelected) ElementTheme.colors.iconAccentPrimary else Color.Transparent,
                    shape = RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp),
                ),
        )
    }
}

@Composable
private fun Inbox.title(): String = when (this) {
    Inbox.Chats -> stringResource(R.string.screen_roomlist_inbox_chats)
    Inbox.All -> stringResource(R.string.screen_roomlist_inbox_all)
    is Inbox.Network -> name
}

@PreviewsDayNight
@Composable
internal fun InboxTabsPreview() = ElementPreview {
    InboxTabs(
        state = InboxState(
            inboxes = persistentListOf(
                InboxSummary(Inbox.Chats, unreadChats = 2),
                InboxSummary(Inbox.Network("Telegram"), unreadChats = 12),
                InboxSummary(Inbox.Network("WhatsApp"), unreadChats = 0),
                InboxSummary(Inbox.All, unreadChats = 14),
            ),
            selected = Inbox.Chats,
        ),
        onSelectInbox = {},
    )
}
