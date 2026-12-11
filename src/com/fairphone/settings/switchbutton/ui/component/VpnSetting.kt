/*
 * Copyright (C) 2026 FairPhone B.V.
 *
 * SPDX-FileCopyrightText: 2026. FairPhone B.V.
 *
 * SPDX-License-Identifier: EUPL-1.2
 */

package com.fairphone.settings.switchbutton.ui.component

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.fairphone.settings.switchbutton.R
import com.fairphone.settings.switchbutton.data.model.VpnError
import com.fairphone.settings.switchbutton.data.model.VpnInfo
import com.fairphone.settings.switchbutton.ui.theme.prefSummaryTextStyle

/** The VPN action: the VPN to use, a hint, and why the switch cannot or could not turn it on. */
@Composable
fun VpnSetting(
    title: String,
    summary: String,
    selected: Boolean,
    enabled: Boolean,
    vpns: List<VpnInfo>,
    selectedVpnKey: String?,
    alwaysOnSetByUser: Boolean,
    error: VpnError?,
    onRadioButtonClicked: () -> Unit,
    onVpnSelected: (VpnInfo) -> Unit,
    onOpenVpnSettings: () -> Unit,
) {
    val workIcon = painterResource(R.drawable.ic_work_outline)
    RadioButtonSetting(
        title = title,
        summary = summary,
        selected = selected,
        enabled = enabled && !alwaysOnSetByUser,
        onRadioButtonClicked = onRadioButtonClicked,
        selectedContent = {
            DropdownSetting(
                title = stringResource(R.string.pref_title_vpn),
                options = vpns.map { it.name },
                selectedOption = vpns.indexOfFirst { it.key == selectedVpnKey }.takeIf { it >= 0 },
                placeholder = stringResource(if (vpns.isEmpty()) R.string.pref_vpn_none else R.string.pref_vpn_choose),
                optionIcons = vpns.map { if (it.isWorkVpn) workIcon else null },
                optionIconDescription = stringResource(R.string.pref_vpn_work),
                enabled = enabled && vpns.isNotEmpty(),
                modifier = Modifier.padding(top = 8.dp),
                onOptionSelected = { onVpnSelected(vpns[it]) },
            )
            Text(
                text = stringResource(R.string.pref_vpn_hint),
                style = prefSummaryTextStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
            if (error != null) {
                Text(
                    text = stringResource(error.messageResId(hasVpns = vpns.isNotEmpty())),
                    style = prefSummaryTextStyle,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        },
        footer = if (alwaysOnSetByUser) {
            {
                Text(
                    text = stringResource(R.string.pref_vpn_always_on_set),
                    style = prefSummaryTextStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
                TextButton(onClick = onOpenVpnSettings) {
                    Text(text = stringResource(R.string.pref_vpn_open_settings))
                }
            }
        } else {
            null
        },
    )
}

private fun VpnError.messageResId(hasVpns: Boolean): Int = when (this) {
    VpnError.VPN_NOT_FOUND -> if (hasVpns) R.string.pref_vpn_error_not_found else R.string.pref_vpn_error_no_vpn
    VpnError.WORK_PROFILE_PAUSED -> R.string.pref_vpn_error_work_profile_paused
    VpnError.CONNECT_FAILED -> R.string.pref_vpn_error_connect_failed
}
