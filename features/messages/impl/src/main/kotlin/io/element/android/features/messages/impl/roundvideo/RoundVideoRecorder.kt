/*
 * Copyright (c) 2026 Vsevolod Hulchuk.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.messages.impl.roundvideo

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.element.android.compound.theme.ElementTheme
import io.element.android.compound.tokens.generated.CompoundIcons
import io.element.android.features.messages.impl.R
import io.element.android.features.messages.impl.messagecomposer.VideoNoteHold
import io.element.android.libraries.designsystem.theme.components.Icon
import io.element.android.libraries.designsystem.theme.components.IconButton
import io.element.android.libraries.designsystem.theme.components.Text
import io.element.android.libraries.ui.strings.CommonStrings
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.delay
import timber.log.Timber

/** Like Telegram, video messages are at most a minute long. */
private const val MAX_DURATION_MS = 60_000L

/**
 * Records a video message ("circle") with the front camera, like Telegram: either while the composer's record
 * button is held ([hold]), or, from the attachment menu, with a tap to start and a tap to stop and send.
 *
 * @param hold the state of the record button when the recorder was opened by holding it, null otherwise.
 * @param onRecorded called with the recorded file, still in its original size: [RoundVideoProcessor] crops it.
 */
@Composable
internal fun RoundVideoRecorder(
    hold: VideoNoteHold?,
    onRecorded: (File) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val permissions = arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
    var hasPermissions by remember {
        mutableStateOf(permissions.all { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED })
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { results ->
        hasPermissions = results.values.all { it }
        if (!hasPermissions) onDismiss()
    }
    LaunchedEffect(Unit) {
        if (!hasPermissions) permissionLauncher.launch(permissions)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.85f)),
            contentAlignment = Alignment.Center,
        ) {
            if (hasPermissions) {
                RecorderContent(hold = hold, onRecorded = onRecorded, onDismiss = onDismiss)
            } else if (hold != null && hold != VideoNoteHold.Holding) {
                // Released while the permissions were being asked for: nothing was recorded.
                LaunchedEffect(Unit) { onDismiss() }
            }
        }
    }
}

@SuppressLint("MissingPermission") // Checked by RoundVideoRecorder before showing it.
@Composable
private fun RecorderContent(
    hold: VideoNoteHold?,
    onRecorded: (File) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    // A TextureView, so the preview can be clipped to a circle.
    val previewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }
    val videoCapture = remember {
        VideoCapture.withOutput(
            Recorder.Builder()
                .setQualitySelector(QualitySelector.from(Quality.SD, FallbackStrategy.higherQualityOrLowerThan(Quality.SD)))
                .build()
        )
    }
    var useFrontCamera by remember { mutableStateOf(true) }
    var recording by remember { mutableStateOf<Recording?>(null) }
    var startedAt by remember { mutableLongStateOf(0L) }
    var elapsedMs by remember { mutableLongStateOf(0L) }
    val currentOnRecorded by rememberUpdatedState(onRecorded)
    var isCameraReady by remember { mutableStateOf(false) }
    // Stopping and cancelling a recording both finalize it: this tells them apart.
    val isCancelled = remember { AtomicBoolean(false) }

    LaunchedEffect(useFrontCamera) {
        val provider = ProcessCameraProvider.awaitInstance(context)
        val preview = Preview.Builder().build().also { it.surfaceProvider = previewView.surfaceProvider }
        val wanted = if (useFrontCamera) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
        // Fall back to the other camera on devices that only have one.
        val selector = listOf(wanted, CameraSelector.DEFAULT_FRONT_CAMERA, CameraSelector.DEFAULT_BACK_CAMERA)
            .firstOrNull { runCatching { provider.hasCamera(it) }.getOrDefault(false) }
        if (selector == null) {
            onDismiss()
            return@LaunchedEffect
        }
        provider.unbindAll()
        runCatching { provider.bindToLifecycle(lifecycleOwner, selector, preview, videoCapture) }
            .onSuccess { isCameraReady = true }
            .onFailure {
                Timber.e(it, "Failed to open the camera for a video message")
                onDismiss()
            }
    }
    DisposableEffect(Unit) {
        onDispose {
            recording?.close()
            ProcessCameraProvider.getInstance(context).get().unbindAll()
        }
    }

    fun stop() {
        recording?.stop()
        recording = null
    }

    fun start() {
        val file = File(context.cacheDir, "video_message_${System.currentTimeMillis()}.mp4")
        startedAt = System.currentTimeMillis()
        recording = videoCapture.output
            .prepareRecording(context, FileOutputOptions.Builder(file).build())
            .withAudioEnabled()
            .start(ContextCompat.getMainExecutor(context)) { event ->
                if (event is VideoRecordEvent.Finalize) {
                    if (isCancelled.get() || event.hasError() && event.error != VideoRecordEvent.Finalize.ERROR_DURATION_LIMIT_REACHED) {
                        file.delete()
                    } else {
                        currentOnRecorded(file)
                    }
                }
            }
    }

    fun cancel() {
        isCancelled.set(true)
        recording?.stop()
        recording = null
        onDismiss()
    }

    // Holding the record button: record as soon as the camera is ready, until the button is released.
    var hasStartedFromHold by remember { mutableStateOf(false) }
    LaunchedEffect(hold, isCameraReady) {
        when (hold) {
            VideoNoteHold.Holding -> if (isCameraReady && !hasStartedFromHold) {
                hasStartedFromHold = true
                start()
            }
            VideoNoteHold.ReleasedToSend -> if (recording != null) stop() else onDismiss()
            VideoNoteHold.ReleasedToCancel -> cancel()
            null -> Unit
        }
    }

    LaunchedEffect(recording) {
        while (recording != null) {
            elapsedMs = System.currentTimeMillis() - startedAt
            if (elapsedMs >= MAX_DURATION_MS) stop()
            delay(50)
        }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(contentAlignment = Alignment.Center) {
            AndroidView(
                factory = { previewView },
                modifier = Modifier
                    .size(300.dp)
                    .clip(CircleShape),
            )
            if (recording != null) {
                Canvas(modifier = Modifier.size(312.dp)) {
                    drawArc(
                        color = Color.White,
                        startAngle = -90f,
                        sweepAngle = 360f * elapsedMs / MAX_DURATION_MS,
                        useCenter = false,
                        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = if (recording != null) {
                val time = "%d:%02d".format(elapsedMs / 60_000, elapsedMs / 1000 % 60)
                if (hold == VideoNoteHold.Holding) "$time   " + stringResource(R.string.screen_room_video_message_slide_to_cancel) else time
            } else {
                stringResource(R.string.screen_room_video_message_hint)
            },
            style = ElementTheme.typography.fontBodyLgMedium,
            color = Color.White,
            modifier = Modifier
                .background(Color.Black.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 4.dp),
        )
        Spacer(modifier = Modifier.height(40.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = ::cancel) {
                Icon(CompoundIcons.Close(), contentDescription = stringResource(CommonStrings.action_cancel), tint = Color.White)
            }
            // The record button: a red dot to start, a red square to stop and send.
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .border(4.dp, Color.White, CircleShape)
                    .padding(8.dp)
                    .clip(if (recording != null) RoundedCornerShape(8.dp) else CircleShape)
                    .background(Color(0xFFE53935))
                    .clickable { if (recording == null) start() else stop() },
            )
            IconButton(
                onClick = { useFrontCamera = !useFrontCamera },
                enabled = recording == null,
            ) {
                Icon(CompoundIcons.Restart(), contentDescription = stringResource(R.string.screen_room_video_message_switch_camera), tint = Color.White)
            }
        }
    }
}
