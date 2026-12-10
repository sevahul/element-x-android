/*
 * Copyright (c) 2026 Vsevolod Hulchuk.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.messages.impl.timeline.components.event.autoplay

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import io.element.android.features.messages.impl.timeline.di.TimelineItemPresenterFactory
import io.element.android.features.messages.impl.timeline.model.event.TimelineItemVideoContent
import io.element.android.libraries.architecture.Presenter
import io.element.android.libraries.matrix.api.media.MatrixMediaLoader
import io.element.android.libraries.matrix.api.media.MediaFile

/**
 * @param localPath the downloaded video, null while it's downloading.
 */
data class AutoplayVideoState(
    val localPath: String?,
)

/**
 * Downloads a GIF or a video message as soon as it's shown, so it plays in the timeline like in Telegram.
 * The presenter lives as long as the room, so the file is only downloaded once.
 */
@AssistedInject
class AutoplayVideoPresenter(
    private val mediaLoader: MatrixMediaLoader,
    @Assisted private val content: TimelineItemVideoContent,
) : Presenter<AutoplayVideoState> {
    @AssistedFactory
    fun interface Factory : TimelineItemPresenterFactory<TimelineItemVideoContent, AutoplayVideoState> {
        override fun create(content: TimelineItemVideoContent): AutoplayVideoPresenter
    }

    // Kept open: closing it deletes the temporary file.
    private var mediaFile: MediaFile? = null

    @Composable
    override fun present(): AutoplayVideoState {
        val localPath by produceState(mediaFile?.path()) {
            if (value == null) {
                mediaLoader.downloadMediaFile(
                    source = content.mediaSource,
                    mimeType = content.mimeType,
                    filename = content.filename,
                ).onSuccess { file ->
                    mediaFile = file
                    value = file.path()
                }
            }
        }
        return AutoplayVideoState(localPath = localPath)
    }
}
