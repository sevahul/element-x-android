/*
 * Copyright (c) 2026 Vsevolod Hulchuk.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.messages.impl.timeline.model.event

import io.element.android.libraries.matrix.api.timeline.item.event.TimelineItemDebugInfoProvider
import org.json.JSONObject

/**
 * The content of an event, its latest edit's when it was edited, to read Telemat's own fields from: the data the
 * bridges add to calls and to media they couldn't bring over (telemat-server docs/FORMAT.md). Null when it can't be read.
 */
internal fun telematContent(debugInfo: TimelineItemDebugInfoProvider): JSONObject? = runCatching {
    val info = debugInfo()
    info.latestEditedJson?.let { JSONObject(it).optJSONObject("content")?.optJSONObject("m.new_content") }
        ?: info.originalJson?.let { JSONObject(it).optJSONObject("content") }
}.getOrNull()
