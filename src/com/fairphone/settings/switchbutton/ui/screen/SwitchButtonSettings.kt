/*
 * Copyright (C) 2025 FairPhone B.V.
 *
 * SPDX-FileCopyrightText: 2025. FairPhone B.V.
 *
 * SPDX-License-Identifier: EUPL-1.2
 */

package com.fairphone.settings.switchbutton.ui.screen

import android.content.Intent
import android.content.res.Configuration
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.booleanResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fairphone.settings.switchbutton.R
import com.fairphone.settings.switchbutton.data.model.LaunchAppMode
import com.fairphone.settings.switchbutton.data.model.LaunchAppModes
import com.fairphone.settings.switchbutton.data.model.SoundProfile
import com.fairphone.settings.switchbutton.data.model.SwitchButtonAction
import com.fairphone.settings.switchbutton.data.model.SwitchState
import com.fairphone.settings.switchbutton.data.model.VpnInfo
import com.fairphone.settings.switchbutton.ui.component.AppSetting
import com.fairphone.settings.switchbutton.ui.component.ConnectedToggleGroup
import com.fairphone.settings.switchbutton.ui.component.DropdownSetting
import com.fairphone.settings.switchbutton.ui.component.SettingsListGroup
import com.fairphone.settings.switchbutton.ui.component.SettingsRadioRow
import com.fairphone.settings.switchbutton.ui.component.SettingsRowIcon
import com.fairphone.settings.switchbutton.ui.component.SettingsSectionFooter
import com.fairphone.settings.switchbutton.ui.component.SettingsSectionHeader
import com.fairphone.settings.switchbutton.ui.component.SwitchCard
import com.fairphone.settings.switchbutton.ui.component.ToggleOption
import com.fairphone.settings.switchbutton.ui.component.VpnSetting
import com.fairphone.settings.switchbutton.ui.theme.SwitchButtonSettingsTheme
import com.fairphone.settings.switchbutton.util.SwitchButtonSettingsUtils

private val SoundProfileOrder = listOf(
    SoundProfile.VIBRATE,
    SoundProfile.SILENT,
    SoundProfile.RING_AND_VIBRATE,
)

@Composable
fun SwitchButtonSettings(
    onNavigateBack: () -> Unit,
    viewModel: SwitchButtonSettingsViewModel = viewModel(factory = SwitchButtonSettingsViewModel.Factory),
) {
    val appSelectorState by viewModel.appSelectorState.collectAsStateWithLifecycle()

    appSelectorState?.let { state ->
        AppSelectorScreen(state = state, onUiEvent = viewModel::onUiEvent)
        return
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        topBar = { SwitchTopAppBar(onNavigateBack = onNavigateBack) },
        modifier = Modifier.fillMaxSize(),
    ) { innerPadding ->
        SwitchButtonSettingsScreen(viewModel, contentPadding = innerPadding)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwitchTopAppBar(onNavigateBack: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    TopAppBar(
        title = {
            Text(
                text = stringResource(R.string.pref_title_switch_button),
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        navigationIcon = {
            IconButton(
                onClick = onNavigateBack,
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = colors.surfaceContainerHighest,
                    contentColor = colors.onSurface,
                ),
                modifier = Modifier.padding(start = 8.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_back),
                    contentDescription = stringResource(R.string.navigate_up),
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = colors.surfaceContainer,
            scrolledContainerColor = colors.surfaceContainer,
            titleContentColor = colors.onSurface,
        ),
    )
}

@Composable
fun SwitchButtonSettingsScreen(
    viewModel: SwitchButtonSettingsViewModel,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val context = LocalContext.current.applicationContext

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { Toast.makeText(context, it, Toast.LENGTH_LONG).show() }
    }

    // VPNs can be added, removed or made always-on in Settings while this screen is in the background.
    LifecycleResumeEffect(Unit) {
        viewModel.onUiEvent(UiEvent.Refresh)
        onPauseOrDispose {}
    }

    SwitchButtonSettingsScreen(
        actions = uiState.switchButtonActions,
        selectedSetting = uiState.selectedSwitchButtonAction,
        switchState = uiState.switchState,
        switchOnLeftEdge = booleanResource(R.bool.switch_on_left_edge),
        onSettingSelected = { setting ->
            viewModel.onUiEvent(UiEvent.SwitchActionSelected(setting))
        },
        soundProfileOptions = uiState.soundProfileOptions,
        onSoundUpSelected = {
            viewModel.onUiEvent(UiEvent.SoundProfileUpSelected(it))
        },
        onSoundDownSelected = {
            viewModel.onUiEvent(UiEvent.SoundProfileDownSelected(it))
        },
        launchAppName = uiState.launchAppName,
        onLaunchAppClick = {
            viewModel.onUiEvent(UiEvent.AppSelectorOpened)
        },
        launchAppMode = uiState.launchAppMode,
        onLaunchAppModeSelected = {
            viewModel.onUiEvent(UiEvent.LaunchAppModeSelected(it))
        },
        vpn = uiState.vpn,
        onVpnSelected = { viewModel.onUiEvent(UiEvent.VpnSelected(it)) },
        onOpenVpnSettings = {
            context.startActivity(Intent(Settings.ACTION_VPN_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        },
        contentPadding = contentPadding,
    )
}

@Composable
fun SwitchButtonSettingsScreen(
    actions: List<SwitchActionSetting>,
    selectedSetting: String,
    switchState: SwitchState,
    switchOnLeftEdge: Boolean,
    onSettingSelected: (SwitchActionSetting) -> Unit,
    onSoundUpSelected: (SoundProfile) -> Unit,
    onSoundDownSelected: (SoundProfile) -> Unit,
    soundProfileOptions: Pair<SoundProfile, SoundProfile>? = null,
    launchAppName: String? = null,
    onLaunchAppClick: () -> Unit = {},
    launchAppMode: LaunchAppMode? = null,
    onLaunchAppModeSelected: (LaunchAppMode) -> Unit = {},
    vpn: VpnUiState = VpnUiState(),
    onVpnSelected: (VpnInfo) -> Unit = {},
    onOpenVpnSettings: () -> Unit = {},
    contentPadding: PaddingValues = PaddingValues(),
) {
    val enabled = switchState == SwitchState.UP || switchState == SwitchState.ERROR
    val switchDown = switchState == SwitchState.DOWN || switchState == SwitchState.PENDING_DOWN
    val selectedAction = actions.find { it.key == selectedSetting }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding)
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
    ) {
        val nothingSelected = selectedSetting == SwitchButtonAction.DoNothing.key
        SwitchCard(
            where = stringResource(
                if (switchOnLeftEdge) R.string.switch_card_edge_left else R.string.switch_card_edge_right
            ),
            action = if (nothingSelected || selectedAction == null) {
                stringResource(R.string.switch_card_flip_down_nothing)
            } else {
                stringResource(R.string.switch_card_flip_down, stringResource(selectedAction.titleResId))
            },
            hint = stringResource(
                if (nothingSelected) R.string.switch_card_choose_below else R.string.switch_card_flip_up_to_stop
            ),
            switchOnLeftEdge = switchOnLeftEdge,
            switchDown = switchDown,
        )

        if (!enabled) {
            SettingsSectionFooter(text = stringResource(R.string.switch_locked_notice))
        }

        actions
            .groupBy { it.category }
            .toList()
            .sortedBy { (category, _) -> category.ordinal }
            .forEach { (category, categoryActions) ->
                val headerResId = category.titleResId
                if (headerResId != null) {
                    SettingsSectionHeader(text = stringResource(headerResId))
                } else {
                    Spacer(Modifier.height(16.dp))
                }

                SettingsListGroup {
                    categoryActions.forEach { action ->
                        val selected = selectedSetting == action.key
                        when (action.key) {
                            SwitchButtonAction.Vpn.key -> VpnSetting(
                                title = stringResource(action.titleResId),
                                summary = action.summaryResId?.let { stringResource(it) },
                                iconResId = action.iconResId,
                                selected = selected,
                                enabled = enabled,
                                vpns = vpn.vpns,
                                selectedVpnKey = vpn.selectedKey,
                                alwaysOnSetByUser = vpn.alwaysOnSetByUser,
                                error = vpn.error.takeIf { switchState == SwitchState.ERROR },
                                onRadioButtonClicked = { onSettingSelected(action) },
                                onVpnSelected = onVpnSelected,
                                onOpenVpnSettings = onOpenVpnSettings,
                            )

                            else -> ActionRow(
                                action = action,
                                selected = selected,
                                enabled = enabled,
                                onClick = { onSettingSelected(action) },
                                soundProfileOptions = soundProfileOptions,
                                onSoundUpSelected = onSoundUpSelected,
                                onSoundDownSelected = onSoundDownSelected,
                                selectedContent = if (action.key == SwitchButtonAction.LaunchApp.key) {
                                    {
                                        LaunchAppSetting(
                                            appName = launchAppName,
                                            mode = launchAppMode,
                                            enabled = enabled,
                                            onAppClick = onLaunchAppClick,
                                            onModeSelected = onLaunchAppModeSelected,
                                        )
                                    }
                                } else {
                                    null
                                },
                            )
                        }
                    }
                }
            }
    }
}

@Composable
private fun ActionRow(
    action: SwitchActionSetting,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    soundProfileOptions: Pair<SoundProfile, SoundProfile>?,
    onSoundUpSelected: (SoundProfile) -> Unit,
    onSoundDownSelected: (SoundProfile) -> Unit,
    selectedContent: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val isSoundProfiles = action.key == SwitchButtonAction.SoundProfiles.key
    val iconResId = action.iconResId

    val summary = when {
        isSoundProfiles && !selected && soundProfileOptions != null -> stringResource(
            R.string.action_summary_sound_profiles,
            stringResource(soundProfileOptions.second.titleResId),
            stringResource(soundProfileOptions.first.titleResId),
        )

        else -> action.summaryResId?.let { stringResource(it) }
    }

    SettingsRadioRow(
        title = stringResource(action.titleResId),
        summary = summary,
        selected = selected,
        enabled = enabled,
        onClick = onClick,
        leading = {
            if (iconResId != null) SettingsRowIcon(iconResId) else MomentsMark(enabled = enabled)
        },
        extraContent = if (selected && selectedContent != null) {
            selectedContent
        } else if (isSoundProfiles && selected) {
            {
                SoundProfileChoice(
                    positionLabel = stringResource(R.string.switch_down),
                    selected = soundProfileOptions?.second,
                    enabled = enabled,
                    onSelected = onSoundDownSelected,
                )
                SoundProfileChoice(
                    positionLabel = stringResource(R.string.switch_up),
                    selected = soundProfileOptions?.first,
                    enabled = enabled,
                    onSelected = onSoundUpSelected,
                )
            }
        } else {
            null
        },
    )
}

@Composable
private fun LaunchAppSetting(
    appName: String?,
    mode: LaunchAppMode?,
    enabled: Boolean,
    onAppClick: () -> Unit,
    onModeSelected: (LaunchAppMode) -> Unit,
) {
    AppSetting(
        title = stringResource(R.string.pref_launch_app_setting_title),
        summary = appName ?: stringResource(R.string.pref_launch_app_none_selected),
        enabled = enabled,
        onClick = onAppClick,
    )
    if (LaunchAppModes.size > 1) {
        DropdownSetting(
            title = stringResource(R.string.pref_launch_app_mode_title),
            options = LaunchAppModes.map { stringResource(it.titleResId) },
            selectedOption = LaunchAppModes.indexOf(mode).takeIf { it >= 0 },
            enabled = enabled,
            onOptionSelected = { onModeSelected(LaunchAppModes[it]) },
        )
    }
}

@Composable
private fun SoundProfileChoice(
    positionLabel: String,
    selected: SoundProfile?,
    enabled: Boolean,
    onSelected: (SoundProfile) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = if (selected != null) {
                stringResource(R.string.sound_profile_choice, positionLabel, stringResource(selected.titleResId))
            } else {
                positionLabel
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant.let { if (enabled) it else it.copy(alpha = 0.38f) },
        )
        ConnectedToggleGroup(
            options = SoundProfileOrder.map {
                ToggleOption(label = stringResource(it.titleResId), iconResId = it.iconResId)
            },
            selectedIndex = selected?.let { SoundProfileOrder.indexOf(it) },
            onSelected = { onSelected(SoundProfileOrder[it]) },
            enabled = enabled,
            showLabels = false,
        )
    }
}

@Composable
private fun MomentsMark(enabled: Boolean) {
    val color = MaterialTheme.colorScheme.primary
    Box(Modifier.size(24.dp)) {
        Box(
            Modifier
                .offset(x = 9.dp, y = 2.dp)
                .size(width = 6.dp, height = 20.dp)
                .background(
                    if (enabled) color else color.copy(alpha = 0.38f),
                    RoundedCornerShape(3.dp),
                ),
        )
    }
}

@Composable
@Preview(heightDp = 1400)
@Preview(heightDp = 1400, uiMode = Configuration.UI_MODE_NIGHT_YES)
private fun SwitchButtonSettings_Preview() {
    SwitchButtonSettingsTheme(dynamicColor = false) {
        Box(Modifier.background(MaterialTheme.colorScheme.surfaceContainer)) {
            val actions = SwitchButtonSettingsUtils.getAllSwitchActions(LocalContext.current).map {
                SwitchActionSetting(
                    key = it.key,
                    titleResId = it.titleResId,
                    summaryResId = it.summaryResId,
                    iconResId = it.iconResId,
                    category = it.category,
                )
            }
            SwitchButtonSettingsScreen(
                actions = actions,
                selectedSetting = SwitchButtonAction.SoundProfiles.key,
                switchState = SwitchState.UP,
                switchOnLeftEdge = true,
                onSettingSelected = {},
                onSoundUpSelected = {},
                onSoundDownSelected = {},
                soundProfileOptions = SoundProfile.RING_AND_VIBRATE to SoundProfile.VIBRATE,
            )
        }
    }
}
