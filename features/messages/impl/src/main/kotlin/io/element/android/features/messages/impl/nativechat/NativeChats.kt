/*
 * Copyright (c) 2026 Vsevolod Hulchuk.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.messages.impl.nativechat

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.element.android.libraries.di.SessionScope
import io.element.android.libraries.di.annotations.ApplicationContext
import io.element.android.libraries.matrix.api.MatrixClient
import io.element.android.libraries.matrix.api.core.RoomId
import org.json.JSONObject
import timber.log.Timber

/** Set by the homeserver's admin: `{"links": {"!room:example.org": "tg://openmessage?user_id=123", ...}}`. */
private const val ACCOUNT_DATA_TYPE = "org.interferolog.native_chats"

// A link to open a messenger's app, for chats it has no link to, like WhatsApp groups.
private const val APP_LINK_PREFIX = "app:"
private val APP_PACKAGES = mapOf(
    "telegram" to listOf("org.telegram.messenger", "org.telegram.messenger.web"),
    "whatsapp" to listOf("com.whatsapp", "com.whatsapp.w4b"),
)

/**
 * Opens a bridged chat in its messenger's app, e.g. a Telegram chat in Telegram: calls can't be bridged, so the
 * call buttons of a bridged chat open it there, to call from there.
 */
@SingleIn(SessionScope::class)
@Inject
class NativeChats(
    @ApplicationContext private val context: Context,
    private val matrixClient: MatrixClient,
) {
    /** Opens the chat of [roomId] in its messenger's app, returns false when it isn't a bridged chat. */
    suspend fun open(roomId: RoomId): Boolean {
        // Fetched each time, so that chats bridged since are found: it's only on a tap.
        val link = matrixClient.getAccountData(ACCOUNT_DATA_TYPE).getOrNull()
            ?.let { runCatching { JSONObject(it).optJSONObject("links")?.optString(roomId.value) }.getOrNull() }
            ?.takeIf { it.isNotEmpty() }
            ?: return false
        val intent = if (link.startsWith(APP_LINK_PREFIX)) {
            APP_PACKAGES[link.removePrefix(APP_LINK_PREFIX)].orEmpty()
                .firstNotNullOfOrNull { context.packageManager.getLaunchIntentForPackage(it) }
        } else {
            Intent(Intent.ACTION_VIEW, link.toUri())
        }
        if (intent == null) {
            Timber.w("No app to open $link")
            return false
        }
        return try {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        } catch (e: ActivityNotFoundException) {
            Timber.w(e, "No app to open $link")
            false
        }
    }
}
