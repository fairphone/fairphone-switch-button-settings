/*
 * Copyright (C) 2026 FairPhone B.V.
 *
 * SPDX-FileCopyrightText: 2026. FairPhone B.V.
 *
 * SPDX-License-Identifier: EUPL-1.2
 */

package com.fairphone.settings.switchbutton.data.model

import android.content.ComponentName
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap

@Immutable
data class AppInfo(
    val name: String,
    val componentName: ComponentName,
    val icon: ImageBitmap,
    val userSerial: Long,
    val isWorkApp: Boolean,
) {
    val id: String = "${componentName.flattenToString()}#$userSerial"
}
