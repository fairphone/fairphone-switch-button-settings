/*
 * Copyright (C) 2025 FairPhone B.V.
 *
 * SPDX-FileCopyrightText: 2025. FairPhone B.V.
 *
 * SPDX-License-Identifier: EUPL-1.2
 */

package com.fairphone.settings.switchbutton.ui.component.appselector.selector

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.fairphone.settings.switchbutton.data.model.AppInfo
import com.fairphone.settings.switchbutton.ui.component.appselector.WorkAppBadge

@Composable
fun AppInfoIcon(appInfo: AppInfo, modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.BottomEnd,
        modifier = modifier
    ) {
        Image(
            bitmap = appInfo.icon,
            contentDescription = appInfo.name,
            contentScale = ContentScale.Fit,
            modifier = Modifier.iconBadge()
        )

        if (appInfo.isWorkApp) {
            WorkAppBadge(Modifier.size(16.dp))
        }
    }
}

@Composable
fun Modifier.iconBadge(
    shape: Shape = CircleShape,
): Modifier = this
    .padding(top = 4.dp, start = 4.dp, end = 4.dp, bottom = 4.dp)
    .clip(shape)
    .border(
        width = 1.dp,
        color = MaterialTheme.colorScheme.outline,
        shape = shape
    )
