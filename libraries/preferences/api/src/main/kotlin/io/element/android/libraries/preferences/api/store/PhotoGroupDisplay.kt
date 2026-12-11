/*
 * Copyright (c) 2026 Vsevolod Hulchuk.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.libraries.preferences.api.store

/** How the timeline shows photos and videos sent together. */
enum class PhotoGroupDisplay {
    /** A gallery of all of them up to 10, a collapsed group with "+N" when there are more. */
    Auto,

    /** Always a gallery of up to 10, the 10th with "+N". */
    Gallery,

    /** Always a collapsed group of 4, like WhatsApp, the 4th with "+N". */
    Collapsed,
}
