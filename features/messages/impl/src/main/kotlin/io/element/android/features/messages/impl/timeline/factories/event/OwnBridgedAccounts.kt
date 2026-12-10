/*
 * Copyright (c) 2026 Vsevolod Hulchuk.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.messages.impl.timeline.factories.event

import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.element.android.libraries.di.SessionScope
import io.element.android.libraries.matrix.api.MatrixClient
import io.element.android.libraries.matrix.api.core.UserId
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject
import timber.log.Timber

/** Set by the homeserver's admin: `{"user_ids": ["@telegram_123:example.org", ...]}`. */
private const val ACCOUNT_DATA_TYPE = "org.interferolog.own_bridged_accounts"

// When the list couldn't be fetched, how long to wait before trying again.
private const val RETRY_DELAY_MILLIS = 60_000L

/**
 * The user's own accounts on bridged networks, e.g. their Telegram account as the bridge shows it on Matrix.
 *
 * A bridge without double puppeting, or history bridged before it was set up, sends the user's own messages as that
 * account: the timeline shows them as the user's, on the right, like their other messages.
 */
@SingleIn(SessionScope::class)
@Inject
class OwnBridgedAccounts(
    private val matrixClient: MatrixClient,
) {
    private val mutex = Mutex()
    private var userIds: Set<UserId>? = null
    private var lastFailureAt = 0L

    suspend fun get(): Set<UserId> {
        userIds?.let { return it }
        return mutex.withLock {
            userIds ?: if (System.currentTimeMillis() - lastFailureAt < RETRY_DELAY_MILLIS) emptySet() else load()
        }
    }

    private suspend fun load(): Set<UserId> {
        return matrixClient.getAccountData(ACCOUNT_DATA_TYPE)
            .mapCatching { json ->
                val ids = json?.let { JSONObject(it).optJSONArray("user_ids") }
                List(ids?.length() ?: 0) { UserId(ids!!.getString(it)) }.toSet()
            }
            .onSuccess { userIds = it }
            .onFailure {
                Timber.w(it, "Couldn't get the user's own bridged accounts")
                lastFailureAt = System.currentTimeMillis()
            }
            .getOrDefault(emptySet())
    }
}
