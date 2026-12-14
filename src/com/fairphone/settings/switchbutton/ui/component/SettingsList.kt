/*
 * Copyright (C) 2026 FairPhone B.V.
 *
 * SPDX-FileCopyrightText: 2026. FairPhone B.V.
 *
 * SPDX-License-Identifier: EUPL-1.2
 */

package com.fairphone.settings.switchbutton.ui.component

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.fairphone.settings.switchbutton.R
import com.fairphone.settings.switchbutton.ui.theme.SettingsRowTitleTextStyle
import com.fairphone.settings.switchbutton.ui.theme.SwitchButtonSettingsTheme

private val GroupShape = RoundedCornerShape(24.dp)
private val RowShape = RoundedCornerShape(4.dp)

private const val DISABLED_CONTENT_ALPHA = 0.38f

@Composable
fun SettingsSectionHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 8.dp, end = 8.dp, top = 26.dp, bottom = 10.dp)
            .semantics { heading() },
    )
}

@Composable
fun SettingsSectionFooter(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 10.dp, end = 10.dp, top = 12.dp),
    )
}

@Composable
fun SettingsListGroup(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(GroupShape)
            .selectableGroup(),
        content = content,
    )
}

@Composable
fun SettingsRadioRow(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    enabled: Boolean = true,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    extraContent: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val tall = summary != null || extraContent != null
    val contentColor = MaterialTheme.colorScheme.onSurface.disabledIf(!enabled)
    val summaryColor = MaterialTheme.colorScheme.onSurfaceVariant.disabledIf(!enabled)

    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clip(RowShape)
            .background(MaterialTheme.colorScheme.surfaceBright)
            .selectable(
                selected = selected,
                enabled = enabled,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .heightIn(min = if (tall) 72.dp else 54.dp)
            .padding(horizontal = 16.dp, vertical = if (tall) 12.dp else 8.dp),
    ) {
        if (leading != null) {
            Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                CompositionLocalProvider(
                    LocalContentColor provides contentColor,
                    content = leading,
                )
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(if (extraContent != null) 10.dp else 0.dp),
            modifier = Modifier.weight(1f),
        ) {
            Column {
                Text(
                    text = title,
                    style = SettingsRowTitleTextStyle,
                    color = contentColor,
                )
                if (summary != null) {
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = summaryColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            extraContent?.invoke(this)
        }

        trailing?.invoke()

        RadioButton(
            selected = selected,
            onClick = null,
            enabled = enabled,
            colors = RadioButtonDefaults.colors(
                unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        )
    }
}

@Composable
fun SettingsRowIcon(iconResId: Int) {
    Icon(
        painter = painterResource(iconResId),
        contentDescription = null,
        modifier = Modifier.size(24.dp),
    )
}

private fun Color.disabledIf(disabled: Boolean): Color =
    if (disabled) copy(alpha = DISABLED_CONTENT_ALPHA) else this

@Composable
@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
private fun SettingsList_Preview() {
    SwitchButtonSettingsTheme(dynamicColor = false) {
        Column(
            Modifier
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(16.dp),
        ) {
            SettingsSectionHeader("Screen and power")
            SettingsListGroup {
                SettingsRadioRow(
                    title = "Flashlight",
                    selected = true,
                    onClick = {},
                    leading = { SettingsRowIcon(R.drawable.ic_flashlight_on) },
                )
                SettingsRadioRow(
                    title = "Do Not Disturb",
                    summary = "Only people and apps you allow",
                    selected = false,
                    onClick = {},
                    leading = { SettingsRowIcon(R.drawable.ic_do_not_disturb_on) },
                )
                SettingsRadioRow(
                    title = "Airplane mode",
                    selected = false,
                    enabled = false,
                    onClick = {},
                    leading = { SettingsRowIcon(R.drawable.ic_airplanemode_active) },
                )
            }
            SettingsSectionFooter("Flip the Switch up to change what it does")
        }
    }
}
