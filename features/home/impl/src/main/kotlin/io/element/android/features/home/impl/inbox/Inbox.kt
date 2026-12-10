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
 * The room list is split by messenger, like folders in Telegram: the chats native to Matrix,
 * one inbox per bridged network (Telegram, WhatsApp...), and everything.
 */
@Immutable
sealed interface Inbox {
    /** Every room that isn't bridged. The default inbox. */
    data object Chats : Inbox

    /** The rooms of one bridged network, e.g. "Telegram". */
    data class Network(val name: String) : Inbox

    /** Every room. */
    data object All : Inbox

    /** A stable key, to save the selected inbox. */
    val key: String
        get() = when (this) {
            Chats -> KEY_CHATS
            All -> KEY_ALL
            is Network -> KEY_NETWORK_PREFIX + name
        }

    companion object {
        private const val KEY_CHATS = "chats"
        private const val KEY_ALL = "all"
        private const val KEY_NETWORK_PREFIX = "network:"

        fun fromKey(key: String): Inbox = when {
            key == KEY_ALL -> All
            key.startsWith(KEY_NETWORK_PREFIX) -> Network(key.removePrefix(KEY_NETWORK_PREFIX))
            else -> Chats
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
)
