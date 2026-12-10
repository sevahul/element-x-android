/*
 * Copyright (c) 2026 Vsevolod Hulchuk.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.home.impl.inbox

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.element.android.compound.theme.ElementTheme
import io.element.android.compound.tokens.generated.CompoundIcons
import io.element.android.libraries.designsystem.theme.components.Icon
import io.element.android.libraries.designsystem.theme.components.Text
import io.element.android.libraries.matrix.api.core.RoomId
import kotlinx.collections.immutable.ImmutableMap

/**
 * The inbox of each room, for the badge on its avatar that tells which messenger a chat is from, e.g. two chats
 * with the same person on Telegram and on WhatsApp.
 *
 * @param bridged the inbox of each bridged room: the other rooms are in the Matrix inbox.
 */
@Immutable
data class RoomInboxes(
    private val bridged: ImmutableMap<RoomId, Inbox.Network>,
) {
    fun of(roomId: RoomId): Inbox = bridged[roomId] ?: Inbox.Matrix
}

/** Null when there are no badges to show: no bridge is set up, or the list only has the rooms of one inbox. */
val LocalRoomInboxes = staticCompositionLocalOf<RoomInboxes?> { null }

/** [avatar] with the badge of the inbox of [roomId] at its bottom end, when [LocalRoomInboxes] has one. */
@Composable
internal fun InboxBadgedAvatar(
    roomId: RoomId,
    avatarSize: Dp,
    modifier: Modifier = Modifier,
    avatar: @Composable () -> Unit,
) {
    val inbox = LocalRoomInboxes.current?.of(roomId)
    Box(modifier = modifier) {
        avatar()
        if (inbox != null) {
            InboxBadge(
                inbox = inbox,
                size = if (avatarSize >= 40.dp) 18.dp else 14.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 3.dp, y = 3.dp),
            )
        }
    }
}

@Composable
internal fun InboxBadge(
    inbox: Inbox,
    size: Dp,
    modifier: Modifier = Modifier,
    borderColor: Color = ElementTheme.colors.bgCanvasDefault,
) {
    val style = inbox.badgeStyle()
    Box(
        modifier = modifier
            .size(size)
            .border(1.5.dp, borderColor, CircleShape)
            .padding(1.5.dp)
            .background(style.color, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (style.icon != null) {
            Icon(
                imageVector = style.icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(size * 0.55f),
            )
        } else {
            Text(
                text = style.letter,
                color = Color.White,
                style = TextStyle(fontSize = (size.value * 0.5f).sp, fontWeight = FontWeight.Bold),
            )
        }
    }
}

private data class BadgeStyle(val color: Color, val icon: ImageVector?, val letter: String = "")

@Composable
private fun Inbox.badgeStyle(): BadgeStyle = when (this) {
    Inbox.All, Inbox.Matrix -> BadgeStyle(color = ElementTheme.colors.iconSecondary, icon = CompoundIcons.ChatSolid())
    // The name may have the account after it, e.g. "Instagram · seva", with several accounts on the network.
    is Inbox.Network -> when (name.lowercase().substringBefore(" · ")) {
        "telegram" -> BadgeStyle(color = Color(0xFF2AABEE), icon = PaperPlane)
        "whatsapp" -> BadgeStyle(color = Color(0xFF25D366), icon = CompoundIcons.VoiceCallSolid())
        "instagram" -> BadgeStyle(color = Color(0xFFE1306C), icon = CompoundIcons.TakePhotoSolid())
        "facebook messenger", "messenger" -> BadgeStyle(color = Color(0xFF0084FF), icon = CompoundIcons.ChatSolid())
        "signal" -> BadgeStyle(color = Color(0xFF3A76F0), icon = CompoundIcons.ChatSolid())
        else -> BadgeStyle(color = ElementTheme.colors.iconAccentPrimary, icon = null, letter = name.take(1).uppercase())
    }
}

/** A paper plane, Telegram's sign. */
private val PaperPlane: ImageVector by lazy {
    ImageVector.Builder(name = "PaperPlane", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
        .path(fill = SolidColor(Color.White)) {
            moveTo(2.2f, 11.2f)
            lineTo(21.0f, 3.6f)
            lineTo(17.6f, 20.4f)
            lineTo(11.6f, 16.0f)
            lineTo(9.0f, 19.0f)
            lineTo(9.2f, 14.6f)
            lineTo(17.2f, 7.2f)
            lineTo(7.6f, 13.2f)
            close()
        }
        .build()
}
