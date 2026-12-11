/*
 * Copyright (c) 2026 Vsevolod Hulchuk.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.preferences.impl

import io.element.android.libraries.matrix.api.MatrixClient
import io.element.android.libraries.preferences.api.store.AppPreferencesStore
import io.element.android.libraries.preferences.api.store.PhotoGroupDisplay
import org.json.JSONObject
import timber.log.Timber

/**
 * Telemat's settings that follow the account to every device and app, the web one included: kept in the
 * `app.telemat.settings` account data (telemat-server docs/FORMAT.md), and copied to this device's preferences.
 */
object TelematSettings {
    private const val ACCOUNT_DATA_TYPE = "app.telemat.settings"
    private const val SEND_VOICE_TRANSCRIPT = "send_voice_transcript"
    private const val PHOTO_GROUPS = "photo_groups"

    /** Applies the settings kept on the account, which another device or app may have changed, to this device. */
    suspend fun pull(client: MatrixClient, store: AppPreferencesStore) {
        val settings = read(client) ?: return
        if (settings.has(SEND_VOICE_TRANSCRIPT)) store.setSendVoiceTranscript(settings.optBoolean(SEND_VOICE_TRANSCRIPT))
        when (settings.optString(PHOTO_GROUPS)) {
            "auto" -> store.setPhotoGroupDisplay(PhotoGroupDisplay.Auto)
            "gallery" -> store.setPhotoGroupDisplay(PhotoGroupDisplay.Gallery)
            "collapsed" -> store.setPhotoGroupDisplay(PhotoGroupDisplay.Collapsed)
        }
    }

    suspend fun setSendVoiceTranscript(client: MatrixClient, enabled: Boolean) = write(client) { put(SEND_VOICE_TRANSCRIPT, enabled) }

    suspend fun setPhotoGroups(client: MatrixClient, display: PhotoGroupDisplay) = write(client) {
        put(
            PHOTO_GROUPS,
            when (display) {
                PhotoGroupDisplay.Auto -> "auto"
                PhotoGroupDisplay.Gallery -> "gallery"
                PhotoGroupDisplay.Collapsed -> "collapsed"
            },
        )
    }

    private suspend fun read(client: MatrixClient): JSONObject? =
        client.getAccountData(ACCOUNT_DATA_TYPE).getOrNull()?.let { runCatching { JSONObject(it) }.getOrNull() }

    private suspend fun write(client: MatrixClient, update: JSONObject.() -> Unit) {
        val settings = (read(client) ?: JSONObject()).apply(update)
        client.setAccountData(ACCOUNT_DATA_TYPE, settings.toString())
            .onFailure { Timber.w(it, "Failed to keep the settings on the account") }
    }
}
