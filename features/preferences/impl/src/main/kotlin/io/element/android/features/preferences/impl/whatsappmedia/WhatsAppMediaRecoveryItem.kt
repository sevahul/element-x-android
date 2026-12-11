/*
 * Copyright (c) 2026 Vsevolod Hulchuk.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.preferences.impl.whatsappmedia

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.element.android.compound.tokens.generated.CompoundIcons
import io.element.android.features.preferences.impl.R
import io.element.android.libraries.designsystem.components.list.ListItemContent
import io.element.android.libraries.designsystem.theme.components.IconSource
import io.element.android.libraries.designsystem.theme.components.ListItem
import io.element.android.libraries.designsystem.theme.components.Text

/**
 * "Recover WhatsApp media": asks for the WhatsApp folder (and nothing else of the phone's storage), then shows how
 * the recovery goes.
 */
@Composable
internal fun WhatsAppMediaRecoveryItem(
    state: WhatsAppMediaRecoveryState,
    onFolderPick: (Uri) -> Unit,
) {
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) onFolderPick(uri)
    }
    ListItem(
        content = { Text(stringResource(R.string.screen_settings_recover_whatsapp_media)) },
        supportingContent = {
            Text(
                when (state) {
                    WhatsAppMediaRecoveryState.Idle -> stringResource(R.string.screen_settings_recover_whatsapp_media_idle)
                    is WhatsAppMediaRecoveryState.Running -> stringResource(
                        R.string.screen_settings_recover_whatsapp_media_running,
                        state.scanned,
                        state.recovered,
                        state.missing,
                    )
                    is WhatsAppMediaRecoveryState.Done -> stringResource(
                        R.string.screen_settings_recover_whatsapp_media_done,
                        state.recovered,
                        state.missing,
                        state.scanned,
                    )
                    is WhatsAppMediaRecoveryState.Failed -> stringResource(R.string.screen_settings_recover_whatsapp_media_failed, state.reason)
                }
            )
        },
        leadingContent = ListItemContent.Icon(IconSource.Vector(CompoundIcons.Download())),
        enabled = state !is WhatsAppMediaRecoveryState.Running,
        onClick = { launcher.launch(WHATSAPP_MEDIA_FOLDER) },
    )
}
