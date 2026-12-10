/*
 * Copyright (c) 2026 Vsevolod Hulchuk.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.home.impl.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.element.android.compound.theme.ElementTheme
import io.element.android.compound.tokens.generated.CompoundIcons
import io.element.android.features.home.impl.R
import io.element.android.libraries.designsystem.theme.components.Icon
import io.element.android.libraries.designsystem.theme.components.Text
import kotlinx.coroutines.launch

/**
 * Like in Telegram, swiping a chat to the left archives it, or unarchives it when it's already archived.
 */
@Composable
internal fun SwipeToArchive(
    isArchived: Boolean,
    onArchiveChange: (isArchived: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val state = rememberSwipeToDismissBoxState()
    val coroutineScope = rememberCoroutineScope()
    SwipeToDismissBox(
        state = state,
        modifier = modifier,
        enableDismissFromStartToEnd = false,
        onDismiss = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) onArchiveChange(!isArchived)
            // Snap back: the chat leaves the list once the archive tag is set.
            coroutineScope.launch { state.reset() }
        },
        backgroundContent = {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ElementTheme.colors.iconSecondary)
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = CompoundIcons.ExportArchive(),
                    contentDescription = null,
                    tint = Color.White,
                )
                Text(
                    text = stringResource(if (isArchived) R.string.screen_roomlist_unarchive else R.string.screen_roomlist_archive),
                    style = ElementTheme.typography.fontBodySmMedium,
                    color = Color.White,
                )
            }
        },
    ) {
        Box(modifier = Modifier.background(ElementTheme.colors.bgCanvasDefault)) {
            content()
        }
    }
}
