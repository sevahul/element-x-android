/*
 * Copyright (c) 2026 Vsevolod Hulchuk.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.preferences.impl.user

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.element.android.compound.theme.ElementTheme
import io.element.android.compound.tokens.generated.CompoundIcons
import io.element.android.features.preferences.impl.R
import io.element.android.libraries.androidutils.system.startSharePlainTextIntent
import io.element.android.libraries.designsystem.theme.components.Button
import io.element.android.libraries.designsystem.theme.components.IconSource
import io.element.android.libraries.designsystem.theme.components.ModalBottomSheet
import io.element.android.libraries.designsystem.theme.components.Text
import io.element.android.libraries.matrix.api.user.MatrixUser
import io.element.android.libraries.qrcode.QrCodeImage

/**
 * The link others open to start a chat with [MatrixUser]: phone cameras open it from the QR code,
 * and Element X opens it as the user's profile.
 */
internal fun MatrixUser.contactLink() = "https://matrix.to/#/${userId.value}"

/**
 * Shows the current user's contact as a QR code, so someone nearby can scan it and text them.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ShareContactBottomSheet(
    matrixUser: MatrixUser,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val link = matrixUser.contactLink()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        scrollable = true,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Text(
            text = matrixUser.displayName ?: matrixUser.userId.value,
            style = ElementTheme.typography.fontHeadingSmMedium,
            color = ElementTheme.colors.textPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        )
        Text(
            text = matrixUser.userId.value,
            style = ElementTheme.typography.fontBodyMdRegular,
            color = ElementTheme.colors.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 4.dp),
        )
        // White background, so the code stays scannable in dark mode.
        QrCodeImage(
            data = link,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(vertical = 16.dp)
                .size(260.dp)
                .background(Color.White, RoundedCornerShape(12.dp))
                .padding(8.dp),
        )
        Text(
            text = stringResource(R.string.screen_share_contact_hint),
            style = ElementTheme.typography.fontBodyMdRegular,
            color = ElementTheme.colors.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        )
        Button(
            text = stringResource(R.string.screen_share_contact_share_link),
            leadingIcon = IconSource.Vector(CompoundIcons.ShareAndroid()),
            onClick = {
                context.startSharePlainTextIntent(
                    activityResultLauncher = null,
                    chooserTitle = null,
                    text = link,
                )
            },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
        )
    }
}
