/*
 * Copyright (c) 2026 Vsevolod Hulchuk.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.messages.impl.timeline.model.event

import org.json.JSONObject

/**
 * A call made on Telegram, which the bridge sends as a notice like "Video call missed" or "Call ended (2 minutes and
 * 5 seconds)": the timeline shows it as a call, like Telegram does.
 *
 * @param isOutgoing whether the user made the call: the sender of the notice is the caller.
 * @param duration how long the call lasted, as "m:ss", null when it didn't connect.
 */
data class BridgedCall(
    val isVideo: Boolean,
    val outcome: Outcome,
    val isOutgoing: Boolean,
    val duration: String?,
) {
    /** [Ringing]: a WhatsApp call the bridge posted while it rang, which hasn't been logged as ended. */
    enum class Outcome { Ended, Missed, Declined, Ringing }

    companion object {
        private val CALL_NOTICE = Regex("^(Video call|Call) (ended|missed|rejected|disconnected)(?: \\((.+)\\))?$")
        private val CALL_STARTED_NOTICE = Regex("^Started a (video )?call$")
        private val WHATSAPP_RINGING = Regex("^Incoming (video )?call\\. Use the WhatsApp app to answer\\.$")

        /** A call from the bridge's `app.telemat.call` field, which events bridged before it existed don't have. */
        fun fromContent(content: JSONObject?, isOutgoing: Boolean): BridgedCall? {
            val call = content?.optJSONObject("app.telemat.call") ?: return null
            val seconds = call.optLong("duration", 0L)
            return BridgedCall(
                isVideo = call.optBoolean("video", false),
                outcome = when (call.optString("state")) {
                    "ringing" -> Outcome.Ringing
                    "missed" -> Outcome.Missed
                    "declined" -> Outcome.Declined
                    "ended" -> Outcome.Ended
                    else -> return null
                },
                isOutgoing = isOutgoing,
                duration = seconds.takeIf { it > 0 }?.let(::formatSeconds),
            )
        }

        /** WhatsApp's "Incoming call. Use the WhatsApp app to answer.", which the bridge edits into how it ended. */
        fun parseRinging(body: String): BridgedCall? {
            val match = WHATSAPP_RINGING.matchEntire(body.trim()) ?: return null
            return BridgedCall(isVideo = match.groupValues[1].isNotEmpty(), outcome = Outcome.Ringing, isOutgoing = false, duration = null)
        }
        private val DURATION_PART = Regex("(\\d+) (hour|minute|second)")

        fun parse(body: String, isOutgoing: Boolean): BridgedCall? {
            val match = CALL_NOTICE.matchEntire(body.trim()) ?: return null
            val (kind, outcome, duration) = match.destructured
            return BridgedCall(
                isVideo = kind == "Video call",
                outcome = when (outcome) {
                    "missed" -> Outcome.Missed
                    "rejected" -> Outcome.Declined
                    else -> Outcome.Ended
                },
                isOutgoing = isOutgoing,
                duration = duration.takeIf { it.isNotEmpty() }?.let(::formatDuration),
            )
        }

        /**
         * The notice the bridge sends when a call starts ringing. Telegram adds the call to the chat when it's over,
         * which the bridge sends as well, so the timeline leaves this one out.
         */
        fun isCallStartedNotice(body: String): Boolean = CALL_STARTED_NOTICE.matches(body.trim())

        /** "1 hour, 2 minutes and 5 seconds" -> "1:02:05", "48 seconds" -> "0:48". */
        private fun formatDuration(text: String): String {
            var seconds = 0L
            DURATION_PART.findAll(text).forEach { part ->
                val value = part.groupValues[1].toLong()
                seconds += when (part.groupValues[2]) {
                    "hour" -> value * 3600
                    "minute" -> value * 60
                    else -> value
                }
            }
            return formatSeconds(seconds)
        }

        private fun formatSeconds(seconds: Long): String {
            val hours = seconds / 3600
            val minutes = seconds % 3600 / 60
            return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, seconds % 60) else "%d:%02d".format(minutes, seconds % 60)
        }
    }
}
