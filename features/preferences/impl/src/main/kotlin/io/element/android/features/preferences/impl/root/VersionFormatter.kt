/*
 * Copyright (c) 2025 Element Creations Ltd.
 * Copyright 2023-2025 New Vector Ltd.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.preferences.impl.root

import android.content.Context
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import io.element.android.features.preferences.impl.R
import io.element.android.libraries.core.meta.BuildMeta
import io.element.android.libraries.di.annotations.ApplicationContext
import io.element.android.services.toolbox.api.strings.StringProvider
import java.text.DateFormat
import java.util.Date

interface VersionFormatter {
    fun get(): String
}

@ContributesBinding(AppScope::class)
class DefaultVersionFormatter(
    private val stringProvider: StringProvider,
    private val buildMeta: BuildMeta,
    @ApplicationContext private val context: Context,
) : VersionFormatter {
    override fun get(): String {
        val version = stringProvider.getString(
            R.string.settings_version_number,
            buildMeta.versionName,
            buildMeta.versionCode.toString()
        )
        // The commit and the install time tell which release is installed: release tags end with the commit,
        // e.g. seva-20261210-1557-6375b4d161 for build 6375b4d1.
        val installedAt = runCatching {
            val installTime = context.packageManager.getPackageInfo(context.packageName, 0).lastUpdateTime
            DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(installTime))
        }.getOrNull()
        val build = stringProvider.getString(R.string.settings_build, buildMeta.gitRevision, installedAt.orEmpty())
        return "$version\n$build"
    }
}
