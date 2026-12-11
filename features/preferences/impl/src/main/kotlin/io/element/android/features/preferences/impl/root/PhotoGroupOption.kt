/*
 * Copyright (c) 2026 Vsevolod Hulchuk.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.preferences.impl.root

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import io.element.android.features.preferences.impl.R
import io.element.android.libraries.designsystem.components.preferences.DropdownOption
import io.element.android.libraries.preferences.api.store.PhotoGroupDisplay

/** The choices of how photos sent together are shown, for the settings dropdown. */
enum class PhotoGroupOption(val display: PhotoGroupDisplay) : DropdownOption {
    Auto(PhotoGroupDisplay.Auto) {
        @Composable
        @ReadOnlyComposable
        override fun getText(): String = stringResource(R.string.screen_settings_photo_groups_auto)
    },
    Gallery(PhotoGroupDisplay.Gallery) {
        @Composable
        @ReadOnlyComposable
        override fun getText(): String = stringResource(R.string.screen_settings_photo_groups_gallery)
    },
    Collapsed(PhotoGroupDisplay.Collapsed) {
        @Composable
        @ReadOnlyComposable
        override fun getText(): String = stringResource(R.string.screen_settings_photo_groups_collapsed)
    };

    companion object {
        fun of(display: PhotoGroupDisplay) = entries.first { it.display == display }
    }
}
