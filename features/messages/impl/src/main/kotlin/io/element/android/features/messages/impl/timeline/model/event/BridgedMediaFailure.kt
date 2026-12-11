/*
 * Copyright (c) 2026 Vsevolod Hulchuk.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.messages.impl.timeline.model.event

import org.json.JSONObject

/**
 * Media a bridge couldn't bring over, which it sends as a notice like "Failed to bridge photo, please view it on the
 * WhatsApp app", followed by the caption: the timeline shows a small badge for the media, and the caption as what the
 * person wrote.
 *
 * @param isPending the bridge is still asking the phone for it ("Old photo. Media will be requested…").
 * @param caption the text sent with the media, if any.
 */
data class BridgedMediaFailure(
    val kind: Kind,
    val isPending: Boolean,
    val caption: String?,
) {
    enum class Kind { Image, Video, Sticker, Voice, Audio, File, Media }

    companion object {
        private val FAILED = Regex("^Failed to (?:bridge|download|reupload) ([a-z ]+?)(?:,| after|:| from|\\.|$)")
        private val PENDING = Regex("^Old ([a-z ]+?)\\. Media will be requested")

        /** Media a bridge couldn't bring over, from its `app.telemat.not_bridged` field. */
        fun fromContent(content: JSONObject?): BridgedMediaFailure? {
            val data = content?.optJSONObject("app.telemat.not_bridged") ?: return null
            return BridgedMediaFailure(
                kind = when (data.optString("media")) {
                    "image" -> Kind.Image
                    "video" -> Kind.Video
                    "sticker" -> Kind.Sticker
                    "voice" -> Kind.Voice
                    "audio" -> Kind.Audio
                    "file" -> Kind.File
                    else -> Kind.Media
                },
                isPending = data.optBoolean("pending", false),
                caption = data.optString("caption").takeIf { it.isNotEmpty() },
            )
        }

        fun parse(body: String): BridgedMediaFailure? {
            val notice = body.substringBefore("\n\n")
            val failed = FAILED.find(notice)
            val pending = if (failed == null) PENDING.find(notice) else null
            val kind = (failed ?: pending)?.groupValues?.get(1) ?: return null
            return BridgedMediaFailure(
                kind = when {
                    kind.startsWith("photo") || kind.startsWith("image") || kind.startsWith("gif") -> Kind.Image
                    kind.startsWith("video") -> Kind.Video
                    kind.startsWith("sticker") -> Kind.Sticker
                    kind.startsWith("voice") -> Kind.Voice
                    kind.startsWith("audio") -> Kind.Audio
                    kind.startsWith("file") || kind.startsWith("document") -> Kind.File
                    else -> Kind.Media
                },
                isPending = pending != null,
                caption = body.substringAfter("\n\n", "").trim().takeIf { it.isNotEmpty() },
            )
        }
    }
}
