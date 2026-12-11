/*
 * Copyright (c) 2026 Vsevolod Hulchuk.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.home.impl.inbox

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList

/**
 * The room list is split by messenger, like folders in Telegram: everything, the chats native to Matrix,
 * and one inbox per bridged network (Telegram, WhatsApp...).
 */
@Immutable
sealed interface Inbox {
    /** Every room. The default inbox. */
    data object All : Inbox

    /** Every room outside a space, which leaves the rooms that aren't bridged. */
    data object Matrix : Inbox

    /** The chats with the bridges' bots, where the bridges are logged in and set up. */
    data object Bots : Inbox

    /** The rooms of one bridged network, e.g. "Telegram". */
    data class Network(val name: String) : Inbox

    /** The rooms of a space of the user's own, by the space's room ID; its name is the [InboxSummary.label]. */
    data class Space(val roomId: String) : Inbox

    /** A stable key, to save the selected inbox. */
    val key: String
        get() = when (this) {
            Matrix -> KEY_MATRIX
            Bots -> KEY_BOTS
            All -> KEY_ALL
            is Network -> KEY_NETWORK_PREFIX + name
            is Space -> KEY_SPACE_PREFIX + roomId
        }

    companion object {
        private const val KEY_MATRIX = "matrix"
        private const val KEY_ALL = "all"
        private const val KEY_BOTS = "bots"
        private const val KEY_NETWORK_PREFIX = "network:"
        private const val KEY_SPACE_PREFIX = "space:"

        fun fromKey(key: String): Inbox = when {
            key == KEY_MATRIX -> Matrix
            key == KEY_BOTS -> Bots
            key.startsWith(KEY_NETWORK_PREFIX) -> Network(key.removePrefix(KEY_NETWORK_PREFIX))
            key.startsWith(KEY_SPACE_PREFIX) -> Space(key.removePrefix(KEY_SPACE_PREFIX))
            else -> All
        }
    }
}

/**
 * @param unreadChats the number of chats with unread notifications in this inbox, archived chats left out.
 * @param label the name shown on the tab of a [Inbox.Space].
 */
@Immutable
data class InboxSummary(
    val inbox: Inbox,
    val unreadChats: Int,
    val label: String? = null,
)

/**
 * The inbox tabs. Null in [io.element.android.features.home.impl.roomlist.RoomListState] when no bridge is set up,
 * as there is nothing to split then.
 */
@Immutable
data class InboxState(
    val inboxes: ImmutableList<InboxSummary>,
    val selected: Inbox,
    val roomInboxes: RoomInboxes? = null,
)
