/*
 * Copyright (C) 2026 FairPhone B.V.
 *
 * SPDX-FileCopyrightText: 2026. FairPhone B.V.
 *
 * SPDX-License-Identifier: EUPL-1.2
 */

package com.fairphone.settings.switchbutton.ui.component

import android.content.res.Configuration
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.fairphone.settings.switchbutton.R
import com.fairphone.settings.switchbutton.ui.theme.SwitchButtonSettingsTheme

private val OuterCorner = 20.dp

private val InnerCorner = 8.dp

data class ToggleOption(
    val label: String,
    val iconResId: Int,
)

@Composable
fun ConnectedToggleGroup(
    options: List<ToggleOption>,
    selectedIndex: Int?,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    showLabels: Boolean = true,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp)
            .selectableGroup(),
    ) {
        options.forEachIndexed { index, option ->
            ToggleSegment(
                option = option,
                checked = index == selectedIndex,
                isFirst = index == 0,
                isLast = index == options.lastIndex,
                enabled = enabled,
                showLabel = showLabels,
                onClick = { onSelected(index) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun ToggleSegment(
    option: ToggleOption,
    checked: Boolean,
    isFirst: Boolean,
    isLast: Boolean,
    enabled: Boolean,
    showLabel: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    fun target(outer: Boolean): Dp = if (checked || outer) OuterCorner else InnerCorner
    val topStart by animateDpAsState(target(isFirst), label = "topStart")
    val bottomStart by animateDpAsState(target(isFirst), label = "bottomStart")
    val topEnd by animateDpAsState(target(isLast), label = "topEnd")
    val bottomEnd by animateDpAsState(target(isLast), label = "bottomEnd")
    val shape = RoundedCornerShape(topStart, topEnd, bottomEnd, bottomStart)

    val colors = MaterialTheme.colorScheme
    val container by animateColorAsState(
        if (checked) colors.primary else colors.secondaryContainer,
        label = "container",
    )
    val content by animateColorAsState(
        if (checked) colors.onPrimary else colors.onSecondaryContainer,
        label = "content",
    )
    val alpha = if (enabled) 1f else 0.38f

    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxHeight()
            .clip(shape)
            .background(container.copy(alpha = container.alpha * alpha))
            .selectable(
                selected = checked,
                enabled = enabled,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .then(if (showLabel) Modifier else Modifier.semantics { contentDescription = option.label })
            .padding(horizontal = if (showLabel) 16.dp else 8.dp),
    ) {
        val contentColor = content.copy(alpha = content.alpha * alpha)
        Icon(
            painter = painterResource(option.iconResId),
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(18.dp),
        )
        if (showLabel) {
            Text(
                text = option.label,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
private fun ConnectedToggleGroup_Preview() {
    SwitchButtonSettingsTheme(dynamicColor = false) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .background(Color.Transparent)
                .padding(16.dp),
        ) {
            val options = listOf(
                ToggleOption("Vibrate", R.drawable.ic_vibration),
                ToggleOption("Silent", R.drawable.ic_notifications_off),
            )
            ConnectedToggleGroup(options = options, selectedIndex = 0, onSelected = {})
            ConnectedToggleGroup(options = options, selectedIndex = 1, onSelected = {})
            ConnectedToggleGroup(
                options = options + ToggleOption("Ring and vibrate", R.drawable.ic_ring_volume),
                selectedIndex = 2,
                onSelected = {},
                showLabels = false,
            )
        }
    }
}
