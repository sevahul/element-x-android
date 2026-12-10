/*
 * Copyright (c) 2026 Vsevolod Hulchuk.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.messages.impl.voicemessages.transcription

import androidx.compose.runtime.staticCompositionLocalOf
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.element.android.libraries.core.coroutine.CoroutineDispatchers
import io.element.android.libraries.di.RoomScope
import io.element.android.libraries.matrix.api.core.EventId
import io.element.android.libraries.matrix.api.core.SessionId
import io.element.android.libraries.matrix.api.media.MatrixMediaLoader
import io.element.android.libraries.matrix.api.media.MediaSource
import io.element.android.libraries.sessionstorage.api.SessionStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import org.json.JSONObject
import timber.log.Timber
import java.io.File
import java.util.concurrent.TimeUnit

sealed interface Transcription {
    data object Loading : Transcription
    data class Done(val text: String) : Transcription
    // The reason, shown to help tell a server problem from a network one.
    data class Failed(val reason: String) : Transcription
}

/** The transcriptions of the room's voice messages, for the timeline to show under them. */
val LocalVoiceTranscriptions = staticCompositionLocalOf<StateFlow<Map<EventId, Transcription>>?> { null }

// Served by the homeserver's stt_proxy Synapse module, which passes the audio to a Whisper service next to it.
private const val TRANSCRIBE_PATH = "/_synapse/client/stt/transcribe"

/**
 * Turns voice and video messages into text with the homeserver's speech-to-text service, like Telegram's "Transcribe".
 *
 * Only the server's users can use it: the audio, decrypted here when the room is encrypted, doesn't leave the
 * server's own infrastructure.
 */
@SingleIn(RoomScope::class)
@Inject
class VoiceTranscriber(
    private val sessionId: SessionId,
    private val sessionStore: SessionStore,
    private val mediaLoader: MatrixMediaLoader,
    private val dispatchers: CoroutineDispatchers,
    okHttpClient: OkHttpClient,
) {
    // Transcribing a long message on a busy GPU can take a while.
    private val httpClient = okHttpClient.newBuilder().readTimeout(2, TimeUnit.MINUTES).build()
    private val transcriptions = MutableStateFlow<Map<EventId, Transcription>>(emptyMap())
    val transcriptionsFlow: StateFlow<Map<EventId, Transcription>> = transcriptions.asStateFlow()

    suspend fun transcribe(eventId: EventId, mediaSource: MediaSource, mimeType: String, filename: String) {
        if (transcriptions.value[eventId] is Transcription.Loading || transcriptions.value[eventId] is Transcription.Done) return
        Timber.i("Transcribing $eventId")
        transcriptions.update { it + (eventId to Transcription.Loading) }
        val result = runCatching {
            val session = sessionStore.getSession(sessionId.value) ?: error("No session")
            mediaLoader.downloadMediaFile(mediaSource, mimeType, filename).getOrThrow().use { mediaFile ->
                withContext(dispatchers.io) {
                    val request = Request.Builder()
                        .url(session.homeserverUrl.trimEnd('/') + TRANSCRIBE_PATH)
                        .header("Authorization", "Bearer ${session.accessToken}")
                        .post(File(mediaFile.path()).asRequestBody(mimeType.toMediaTypeOrNull()))
                        .build()
                    httpClient.newCall(request).execute().use { response ->
                        check(response.isSuccessful) { "HTTP ${response.code}: ${response.body.string().take(200)}" }
                        JSONObject(response.body.string()).getString("text")
                    }
                }
            }
        }
        transcriptions.update { map ->
            map + (eventId to result.fold(onSuccess = { Transcription.Done(it) }, onFailure = { Transcription.Failed(it.message ?: it::class.java.simpleName) }))
        }
        result.exceptionOrNull()?.let { Timber.w(it, "Failed to transcribe voice message") }
    }
}
