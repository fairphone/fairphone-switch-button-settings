/*
 * Copyright (C) 2026 FairPhone B.V.
 *
 * SPDX-FileCopyrightText: 2026. FairPhone B.V.
 *
 * SPDX-License-Identifier: EUPL-1.2
 */

package com.fairphone.settings.switchbutton.ui.component

import android.content.res.Configuration
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.fairphone.settings.switchbutton.ui.theme.SettingsRowTitleTextStyle
import com.fairphone.settings.switchbutton.ui.theme.SwitchButtonSettingsTheme

private val KnobTopDown = 46.dp
private val KnobTopUp = 26.dp
private const val KNOB_ANIMATION_MS = 200

@Composable
fun SwitchCard(
    where: String,
    action: String,
    hint: String,
    switchOnLeftEdge: Boolean,
    switchDown: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(18.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceBright)
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = 20.dp, vertical = 18.dp),
    ) {
        EdgeDrawing(switchOnLeftEdge = switchOnLeftEdge, switchDown = switchDown)

        Column(Modifier.weight(1f)) {
            Text(
                text = where,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = action,
                style = SettingsRowTitleTextStyle,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = hint,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun EdgeDrawing(switchOnLeftEdge: Boolean, switchDown: Boolean) {
    val knobTop by animateDpAsState(
        targetValue = if (switchDown) KnobTopDown else KnobTopUp,
        animationSpec = tween(KNOB_ANIMATION_MS, easing = LinearOutSlowInEasing),
        label = "knobTop",
    )
    val colors = MaterialTheme.colorScheme

    // The switch is on a physical edge, so the drawing is never mirrored for RTL.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            Modifier
                .size(width = 56.dp, height = 112.dp)
                .clearAndSetSemantics {},
        ) {
            Box(
                Modifier
                    .offset(x = if (switchOnLeftEdge) 16.dp else 0.dp)
                    .size(width = 40.dp, height = 112.dp)
                    .border(2.dp, colors.onSurfaceVariant, RoundedCornerShape(12.dp)),
            )
            Box(
                Modifier
                    .offset(x = if (switchOnLeftEdge) 11.dp else 43.dp, y = 26.dp)
                    .size(width = 2.dp, height = 50.dp)
                    .background(colors.outlineVariant, RoundedCornerShape(1.dp)),
            )
            Box(
                Modifier
                    .offset(x = if (switchOnLeftEdge) 9.dp else 41.dp, y = knobTop)
                    .size(width = 6.dp, height = 30.dp)
                    .background(colors.primary, RoundedCornerShape(3.dp)),
            )
        }
    }
}

@Composable
@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
private fun SwitchCard_Preview() {
    SwitchButtonSettingsTheme(dynamicColor = false) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            SwitchCard(
                where = "The Switch, on the left edge",
                action = "Flip it down: Flashlight",
                hint = "Flip it back up to stop",
                switchOnLeftEdge = true,
                switchDown = true,
            )
            SwitchCard(
                where = "The Switch, on the right edge",
                action = "Flip it down: nothing happens",
                hint = "Choose what it does below",
                switchOnLeftEdge = false,
                switchDown = false,
            )
        }
    }
}
