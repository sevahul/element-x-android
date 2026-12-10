/*
 * Copyright (c) 2026 Vsevolod Hulchuk.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.libraries.textcomposer.model

/** Recording a video message ("circle") by holding the composer's record button in video mode, like Telegram. */
sealed interface VideoNoteEvent {
    data object Start : VideoNoteEvent

    /** The finger moved while holding the button, by [x] and [y] pixels from where it went down. */
    data class Drag(val x: Float, val y: Float) : VideoNoteEvent

    /** The finger slid up to the lock: recording goes on once it's lifted, until it's stopped or cancelled. */
    data object Lock : VideoNoteEvent

    /**
     * A voice message is recorded while the button is held, or not anymore: the recording bar shows over the composer
     * while it's held, like for a video message. [Drag] tells how far the finger moved.
     */
    data class VoiceHold(val isHolding: Boolean) : VideoNoteEvent

    /** The button was released: send the video message, or drop it when the finger slid away to cancel. */
    data class Stop(val cancel: Boolean) : VideoNoteEvent
}
