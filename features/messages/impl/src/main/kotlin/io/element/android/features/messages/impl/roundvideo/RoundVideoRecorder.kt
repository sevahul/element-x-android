/*
 * Copyright (c) 2026 Vsevolod Hulchuk.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.messages.impl.roundvideo

import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.window.Popup
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.WindowInsets
import kotlin.math.roundToInt
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.RepeatMode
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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.BoxWithConstraints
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
 * Records a video message ("circle"), like Telegram: either while the composer's record button is held ([hold]), with
 * the recording bar in place of the composer, where sliding left cancels and sliding up locks, or, from the
 * attachment menu, with a tap to start and a tap to stop and send.
 *
 * @param hold the state of the record button when the recorder was opened by holding it, null otherwise.
 * @param dragX how far the finger holding the button slid, in pixels, to move the controls with it.
 * @param onRecorded called with the recorded file, still in its original size: [RoundVideoProcessor] crops it.
 */
@Composable
internal fun RoundVideoRecorder(
    hold: VideoNoteHold?,
    onRecorded: (File) -> Unit,
    onDismiss: () -> Unit,
    dragX: Float = 0f,
    dragY: Float = 0f,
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

    RecorderPopup(onDismiss = onDismiss) { bottomInset ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.85f)),
            contentAlignment = Alignment.Center,
        ) {
            if (hasPermissions) {
                RecorderContent(
                    hold = hold,
                    dragX = dragX,
                    dragY = dragY,
                    bottomInset = bottomInset,
                    onRecorded = onRecorded,
                    onDismiss = onDismiss,
                )
            } else if (hold != null && hold != VideoNoteHold.Holding && hold != VideoNoteHold.Locked) {
                // Released while the permissions were being asked for: nothing was recorded.
                LaunchedEffect(Unit) { onDismiss() }
            }
        }
    }
}

@SuppressLint("MissingPermission") // Checked by RoundVideoRecorder before showing it.
@Composable
private fun BoxScope.RecorderContent(
    hold: VideoNoteHold?,
    dragX: Float,
    dragY: Float,
    bottomInset: Dp,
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
        // The recording is persistent, so switching cameras while recording carries on with the same video.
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
            .asPersistentRecording()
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
            VideoNoteHold.Locked -> Unit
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

    // The circle, in the room left above the controls, so it never covers the recording bar or the lock.
    val topInset = with(LocalDensity.current) { WindowInsets.statusBars.getTop(this).toDp() }
    val controlsHeight = if (hold != null) 180.dp else 190.dp
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = topInset + 16.dp, bottom = bottomInset + controlsHeight),
        contentAlignment = Alignment.Center,
    ) {
        val previewSize = minOf(maxWidth - 32.dp, maxHeight - 16.dp, 360.dp).coerceAtLeast(120.dp)
        AndroidView(
            factory = { previewView },
            modifier = Modifier
                .size(previewSize)
                .clip(CircleShape),
        )
        if (recording != null) {
            Canvas(modifier = Modifier.size(previewSize + 12.dp)) {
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

    val switchCamera = @Composable { modifier: Modifier ->
        IconButton(
            onClick = { useFrontCamera = !useFrontCamera },
            modifier = modifier.background(Color.Black.copy(alpha = 0.4f), CircleShape),
        ) {
            Icon(CompoundIcons.Restart(), contentDescription = stringResource(R.string.screen_room_video_message_switch_camera), tint = Color.White)
        }
    }

    if (hold != null) {
        HoldRecordingBar(
            isLocked = hold == VideoNoteHold.Locked,
            elapsedMs = elapsedMs,
            dragX = dragX,
            dragY = dragY,
            buttonIcon = CompoundIcons.VideoCallSolid(),
            onCancel = ::cancel,
            onSend = ::stop,
            switchCamera = switchCamera,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = bottomInset),
        )
    } else {
        TapControls(
            isRecording = recording != null,
            elapsedMs = elapsedMs,
            onCancel = ::cancel,
            onRecordClick = { if (recording == null) start() else stop() },
            switchCamera = switchCamera,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = bottomInset + 32.dp),
        )
    }
}

/**
 * Telegram's recording bar, in place of the composer: the time with a blinking dot, "Slide to cancel" which follows
 * the finger, the lock above the record button, and the record button under the finger. Once locked, the bar has a
 * cancel button and the record button sends.
 */
@Composable
internal fun HoldRecordingBar(
    isLocked: Boolean,
    elapsedMs: Long,
    dragX: Float,
    dragY: Float,
    buttonIcon: ImageVector,
    onCancel: () -> Unit,
    onSend: () -> Unit,
    switchCamera: (@Composable (Modifier) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    // The distances at which the composer's gesture cancels and locks.
    val cancelDistancePx = with(density) { 120.dp.toPx() }
    val lockDistancePx = with(density) { 100.dp.toPx() }
    val cancelProgress = (-dragX / cancelDistancePx).coerceIn(0f, 1f)
    val lockProgress = (-dragY / lockDistancePx).coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 8.dp, end = 4.dp, bottom = 6.dp)
            .height(200.dp),
    ) {
        switchCamera?.invoke(Modifier.align(Alignment.BottomStart).padding(bottom = 64.dp))
        // The bar, behind the record button.
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(end = 36.dp)
                .height(52.dp)
                .background(ElementTheme.colors.bgCanvasDefault, RoundedCornerShape(26.dp))
                .padding(start = 18.dp, end = 52.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BlinkingDot()
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "%d:%02d,%d".format(elapsedMs / 60_000, elapsedMs / 1000 % 60, elapsedMs / 100 % 10),
                style = ElementTheme.typography.fontBodyLgMedium,
                color = ElementTheme.colors.textPrimary,
            )
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                if (isLocked) {
                    Text(
                        text = stringResource(CommonStrings.action_cancel),
                        style = ElementTheme.typography.fontBodyLgMedium,
                        color = ElementTheme.colors.textCriticalPrimary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onCancel)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                } else {
                    Text(
                        text = stringResource(R.string.screen_room_video_message_slide_to_cancel),
                        style = ElementTheme.typography.fontBodyLgRegular,
                        color = ElementTheme.colors.textSecondary,
                        modifier = Modifier
                            .offset { IntOffset((dragX * 0.6f).roundToInt(), 0) }
                            .alpha(1f - cancelProgress),
                    )
                }
            }
        }
        // The lock, above the record button: it rises to meet the finger as it slides up.
        if (!isLocked) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 100.dp)
                    .offset { IntOffset(0, (dragY * 0.3f).roundToInt()) }
                    .width(44.dp)
                    .background(ElementTheme.colors.bgCanvasDefault, RoundedCornerShape(22.dp))
                    .padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    imageVector = if (lockProgress >= 1f) CompoundIcons.LockSolid() else CompoundIcons.Lock(),
                    contentDescription = null,
                    tint = ElementTheme.colors.iconPrimary,
                    modifier = Modifier.size(22.dp),
                )
                Icon(
                    imageVector = CompoundIcons.ChevronUp(),
                    contentDescription = null,
                    tint = ElementTheme.colors.iconSecondary,
                    modifier = Modifier
                        .size(18.dp)
                        .alpha(1f - lockProgress),
                )
            }
        }
        // The record button, under the finger while it's held, a send button once locked.
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset { IntOffset(dragX.roundToInt(), dragY.roundToInt()) }
                .offset(x = 8.dp, y = 16.dp)
                .size(84.dp)
                .background(ElementTheme.colors.iconAccentPrimary, CircleShape)
                .then(if (isLocked) Modifier.clickable(onClick = onSend) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (isLocked) CompoundIcons.SendSolid() else buttonIcon,
                contentDescription = if (isLocked) stringResource(CommonStrings.action_send) else null,
                tint = Color.White,
                modifier = Modifier.size(32.dp),
            )
        }
    }
}

@Composable
private fun BlinkingDot() {
    val transition = rememberInfiniteTransition(label = "recording dot")
    val alpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.2f,
        animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse),
        label = "recording dot alpha",
    )
    Box(
        modifier = Modifier
            .size(10.dp)
            .alpha(alpha)
            .background(Color(0xFFE53935), CircleShape),
    )
}

/** The controls when recording from the attachment menu: a tap starts, a tap stops and sends. */
@Composable
private fun TapControls(
    isRecording: Boolean,
    elapsedMs: Long,
    onCancel: () -> Unit,
    onRecordClick: () -> Unit,
    switchCamera: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = if (isRecording) {
                "%d:%02d".format(elapsedMs / 60_000, elapsedMs / 1000 % 60)
            } else {
                stringResource(R.string.screen_room_video_message_hint)
            },
            style = ElementTheme.typography.fontBodyLgMedium,
            color = Color.White,
            modifier = Modifier
                .background(Color.Black.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 4.dp),
        )
        Spacer(modifier = Modifier.height(32.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onCancel) {
                Icon(CompoundIcons.Close(), contentDescription = stringResource(CommonStrings.action_cancel), tint = Color.White)
            }
            // The record button: a red dot to start, a red square to stop and send.
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .border(4.dp, Color.White, CircleShape)
                    .padding(8.dp)
                    .clip(if (isRecording) RoundedCornerShape(8.dp) else CircleShape)
                    .background(Color(0xFFE53935))
                    .clickable(onClick = onRecordClick),
            )
            switchCamera(Modifier)
        }
    }
}

/**
 * The recorder's window, over the room: a popup that doesn't take the focus, so the keyboard stays as it is, like in
 * Telegram, where a dialog would close it. [content] gets the height of the keyboard or navigation bar at the bottom,
 * which the popup doesn't get itself.
 */
@Composable
internal fun RecorderPopup(
    onDismiss: () -> Unit,
    content: @Composable (bottomInset: Dp) -> Unit,
) {
    val density = LocalDensity.current
    val bottomInset = with(density) {
        maxOf(WindowInsets.ime.getBottom(density), WindowInsets.navigationBars.getBottom(density)).toDp()
    }
    Popup(
        // The whole window, wherever the composer that shows it is.
        popupPositionProvider = WindowPositionProvider,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = false, dismissOnBackPress = false, dismissOnClickOutside = false, clippingEnabled = false),
    ) {
        content(bottomInset)
    }
}

private object WindowPositionProvider : PopupPositionProvider {
    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize) = IntOffset.Zero
}
