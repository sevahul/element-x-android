/*
 * Copyright (c) 2026 Vsevolod Hulchuk.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.messages.impl.timeline.components.event.autoplay

import android.view.TextureView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.delay
import java.io.File

/**
 * Plays a local video without controls, like GIFs and video messages in Telegram's chats.
 *
 * It draws into a [TextureView], so it can be clipped, e.g. to a circle.
 *
 * @param path the video file.
 * @param withSound false to play muted, in a loop; true to play once with sound, from the start.
 * @param onEnded called when a playback with sound reaches the end.
 * @param onProgress the playback position, from 0 to 1, while playing with sound.
 */
@Composable
internal fun AutoplayVideoPlayer(
    path: String,
    withSound: Boolean,
    modifier: Modifier = Modifier,
    onEnded: () -> Unit = {},
    onProgress: (Float) -> Unit = {},
) {
    val context = LocalContext.current
    val player = remember { ExoPlayer.Builder(context).build() }
    var hasFirstFrame by remember { mutableStateOf(false) }
    val currentOnEnded by rememberUpdatedState(onEnded)
    val currentOnProgress by rememberUpdatedState(onProgress)
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onRenderedFirstFrame() {
                hasFirstFrame = true
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) currentOnEnded()
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }
    LaunchedEffect(path) {
        player.setMediaItem(MediaItem.fromUri(File(path).toURI().toString()))
        player.prepare()
        player.playWhenReady = true
    }
    LaunchedEffect(withSound) {
        player.volume = if (withSound) 1f else 0f
        player.repeatMode = if (withSound) Player.REPEAT_MODE_OFF else Player.REPEAT_MODE_ONE
        if (withSound) {
            player.seekTo(0)
            player.play()
            while (true) {
                val duration = player.duration.takeIf { it > 0 } ?: 1L
                currentOnProgress((player.currentPosition.toFloat() / duration).coerceIn(0f, 1f))
                delay(50)
            }
        } else if (player.playbackState == Player.STATE_ENDED) {
            player.seekTo(0)
            player.play()
        }
    }
    AndroidView(
        factory = { TextureView(it).also(player::setVideoTextureView) },
        // Hidden until the first frame is drawn, so the thumbnail below stays visible until then.
        modifier = modifier.alpha(if (hasFirstFrame) 1f else 0f),
    )
}
