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

    /** Every room that isn't bridged. */
    data object Matrix : Inbox

    /** The rooms of one bridged network, e.g. "Telegram". */
    data class Network(val name: String) : Inbox

    /** A stable key, to save the selected inbox. */
    val key: String
        get() = when (this) {
            Matrix -> KEY_MATRIX
            All -> KEY_ALL
            is Network -> KEY_NETWORK_PREFIX + name
        }

    companion object {
        private const val KEY_MATRIX = "matrix"
        private const val KEY_ALL = "all"
        private const val KEY_NETWORK_PREFIX = "network:"

        fun fromKey(key: String): Inbox = when {
            key == KEY_MATRIX -> Matrix
            key.startsWith(KEY_NETWORK_PREFIX) -> Network(key.removePrefix(KEY_NETWORK_PREFIX))
            else -> All
        }
    }
}

/**
 * @param unreadChats the number of chats with unread notifications in this inbox, archived chats left out.
 */
@Immutable
data class InboxSummary(
    val inbox: Inbox,
    val unreadChats: Int,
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
