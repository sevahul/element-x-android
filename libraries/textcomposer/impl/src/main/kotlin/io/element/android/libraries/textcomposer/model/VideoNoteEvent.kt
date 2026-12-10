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

    /** The button was released: send the video message, or drop it when the finger slid away to cancel. */
    data class Stop(val cancel: Boolean) : VideoNoteEvent
}
