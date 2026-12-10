/*
 * Copyright (c) 2026 Vsevolod Hulchuk.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.home.impl.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import io.element.android.compound.theme.ElementTheme
import io.element.android.compound.tokens.generated.CompoundIcons
import io.element.android.features.home.impl.R
import io.element.android.features.home.impl.roomlist.ArchivedChat
import io.element.android.features.home.impl.roomlist.ArchivedChatsSummary
import io.element.android.libraries.designsystem.atomic.atoms.UnreadIndicatorAtom
import io.element.android.libraries.designsystem.components.avatar.AvatarSize
import io.element.android.libraries.designsystem.preview.ElementPreview
import io.element.android.libraries.designsystem.preview.PreviewsDayNight
import io.element.android.libraries.designsystem.theme.components.Icon
import io.element.android.libraries.designsystem.theme.components.Text
import kotlinx.collections.immutable.persistentListOf

/**
 * The "Archived chats" entry at the top of the room list, like in Telegram.
 * It shows the names of the most recent archived chats, unread ones in bold, and how many of them are unread.
 */
@Composable
internal fun ArchivedChatsRow(
    summary: ArchivedChatsSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .heightIn(min = minHeight)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(AvatarSize.RoomListItem.dp)
                .background(ElementTheme.colors.bgSubtleSecondary, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = CompoundIcons.ExportArchive(),
                contentDescription = null,
                tint = ElementTheme.colors.iconSecondary,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.screen_roomlist_archived_chats),
                style = ElementTheme.typography.fontBodyLgMedium,
                color = ElementTheme.colors.textPrimary,
                maxLines = 1,
            )
            // Like Telegram: the names of unread chats stand out.
            val unreadColor = ElementTheme.colors.textPrimary
            Text(
                text = buildAnnotatedString {
                    summary.chats.forEachIndexed { index, chat ->
                        if (index > 0) append(", ")
                        if (chat.isUnread) {
                            withStyle(SpanStyle(color = unreadColor, fontWeight = FontWeight.SemiBold)) { append(chat.name) }
                        } else {
                            append(chat.name)
                        }
                    }
                },
                style = ElementTheme.typography.fontBodyMdRegular,
                color = ElementTheme.colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (summary.unreadCount > 0) {
            // Grey, like Telegram: archived chats should not compete for attention.
            UnreadIndicatorAtom(
                count = summary.unreadCount.toLong(),
                color = ElementTheme.colors.iconQuaternary,
            )
        }
    }
}

@PreviewsDayNight
@Composable
internal fun ArchivedChatsRowPreview() = ElementPreview {
    ArchivedChatsRow(
        summary = ArchivedChatsSummary(
            chats = persistentListOf(
                ArchivedChat(name = "Alice", isUnread = true),
                ArchivedChat(name = "Old project", isUnread = false),
                ArchivedChat(name = "News channel", isUnread = true),
            ),
            unreadCount = 3,
        ),
        onClick = {},
    )
}
