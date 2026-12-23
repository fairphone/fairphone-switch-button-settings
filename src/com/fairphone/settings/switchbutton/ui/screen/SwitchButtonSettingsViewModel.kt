/*
 * Copyright (C) 2025 FairPhone B.V.
 *
 * SPDX-FileCopyrightText: 2025. FairPhone B.V.
 *
 * SPDX-License-Identifier: EUPL-1.2
 */

package com.fairphone.settings.switchbutton.ui.screen

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.fairphone.settings.switchbutton.R
import com.fairphone.settings.switchbutton.data.model.AppInfo
import com.fairphone.settings.switchbutton.data.model.LaunchAppMode
import com.fairphone.settings.switchbutton.data.model.SoundProfile
import com.fairphone.settings.switchbutton.data.model.SwitchActionCategory
import com.fairphone.settings.switchbutton.data.model.SwitchButtonAction
import com.fairphone.settings.switchbutton.data.model.SwitchState
import com.fairphone.settings.switchbutton.data.model.VpnError
import com.fairphone.settings.switchbutton.data.model.VpnInfo
import com.fairphone.settings.switchbutton.data.prefs.AppPrefs
import com.fairphone.settings.switchbutton.util.SwitchButtonSettingsUtils
import com.fairphone.settings.switchbutton.util.VpnController
import com.fairphone.settings.switchbutton.util.getAppName
import com.fairphone.settings.switchbutton.util.getLaunchableApps
import com.fairphone.settings.switchbutton.util.getUserForSerial
import com.fairphone.settings.switchbutton.util.hasWorkProfile
import com.fairphone.settings.switchbutton.util.launcherAppsChanges
import com.fairphone.settings.switchbutton.util.userManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted.Companion.WhileSubscribed
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SwitchButtonSettingsViewModel(
    context: Application,
    private val appPrefs: AppPrefs,
    private val vpnController: VpnController,
) : AndroidViewModel(context) {

    private val switchStateFlow = appPrefs.getLastKnownSwitchStateFlow()

    private val selectedSwitchActionFlow: MutableStateFlow<String> =
        MutableStateFlow(SwitchButtonSettingsUtils.getCurrentSwitchButtonAction(context).key)

    private val switchButtonActions: MutableStateFlow<List<SwitchActionSetting>> =
        MutableStateFlow(emptyList())

    private val soundProfileOptions = combine(
        appPrefs.getSoundProfileUpFlow(),
        appPrefs.getSoundProfileDownFlow()
    ) { up, down ->
        Pair(up, down)
    }

    private val launchAppName = combine(
        appPrefs.getLaunchAppComponentFlow(),
        appPrefs.getLaunchAppUserSerialFlow(),
        context.launcherAppsChanges(),
    ) { component, userSerial, _ ->
        component?.let { context.getAppName(it, userSerial) }
    }.flowOn(Dispatchers.IO)

    private val launchAppOptions = combine(
        launchAppName,
        appPrefs.getLaunchAppModeFlow(),
    ) { appName, mode ->
        Pair(appName, mode)
    }

    private val _appSelectorState: MutableStateFlow<AppSelectorState?> = MutableStateFlow(null)

    /** `null` while the app selector is closed. */
    val appSelectorState: StateFlow<AppSelectorState?> = _appSelectorState.asStateFlow()

    private val _messages = MutableSharedFlow<Int>(extraBufferCapacity = 1)

    /** One-time messages, as string resource ids, to show in a toast. */
    val messages: SharedFlow<Int> = _messages.asSharedFlow()

    private val hasWorkProfileFlow = MutableStateFlow(context.hasWorkProfile())

    private val vpnsFlow = MutableStateFlow<List<VpnInfo>>(emptyList())

    /** Users with an always-on VPN that the switch did not set. */
    private val alwaysOnUsersFlow = MutableStateFlow<Set<Int>>(emptySet())

    private val vpnUiState = combine(
        vpnsFlow,
        alwaysOnUsersFlow,
        appPrefs.getSelectedVpnFlow(),
        appPrefs.getVpnErrorFlow(),
    ) { vpns, alwaysOnUsers, selectedKey, error ->
        val userId = selectedKey?.let { VpnInfo.parseKey(it)?.second }
            ?: vpns.singleOrNull()?.userId
            ?: context.userId
        VpnUiState(
            vpns = vpns,
            selectedKey = selectedKey,
            alwaysOnSetByUser = userId in alwaysOnUsers,
            error = error,
        )
    }

    val uiState = combine(
        switchStateFlow,
        switchButtonActions,
        selectedSwitchActionFlow,
        soundProfileOptions,
        combine(launchAppOptions, vpnUiState, hasWorkProfileFlow, ::Triple),
    ) { switchState, switchButtonActions, selectedSwitchAction, soundProfileOptions, (launchAppOptions, vpn, hasWorkProfile) ->
        UiState(
            switchState = switchState,
            // Without a VPN or a work profile the action is hidden, unless it is selected.
            switchButtonActions = switchButtonActions.filter {
                when (it.key) {
                    SwitchButtonAction.Vpn.key -> vpn.vpns.isNotEmpty() || selectedSwitchAction == it.key
                    SwitchButtonAction.WorkProfile.key -> hasWorkProfile || selectedSwitchAction == it.key
                    else -> true
                }
            },
            selectedSwitchButtonAction = selectedSwitchAction,
            soundProfileOptions = soundProfileOptions,
            launchAppName = launchAppOptions.first,
            launchAppMode = launchAppOptions.second,
            vpn = vpn,
        )
    }.stateIn(
        scope = viewModelScope,
        started = WhileSubscribed(5000),
        initialValue = UiState(
            switchState = SwitchState.UP,
            switchButtonActions = switchButtonActions.value,
            selectedSwitchButtonAction = selectedSwitchActionFlow.value,
        )
    )

    private val context: Context
        get() = getApplication<Application>().applicationContext

    init {
        viewModelScope.launch {
            switchButtonActions.value = getSwitchButtonActions()
        }
    }

    private fun getSwitchButtonActions(): List<SwitchActionSetting> {
        return SwitchButtonSettingsUtils.getAllSwitchActions(context).map {
            SwitchActionSetting(
                key = it.key,
                titleResId = it.titleResId,
                summaryResId = it.summaryResId,
                iconResId = it.iconResId,
                category = it.category,
            )
        }
    }

    fun onUiEvent(event: UiEvent) = viewModelScope.launch {
        when (event) {
            is UiEvent.SwitchActionSelected -> {
                onSwitchActionSelected(event.setting)
            }

            is UiEvent.SoundProfileUpSelected -> {
                onSoundProfileUpSelected(event.profile)
            }

            is UiEvent.SoundProfileDownSelected -> {
                onSoundProfileDownSelected(event.profile)
            }

            is UiEvent.LaunchAppModeSelected -> {
                appPrefs.setLaunchAppMode(event.mode)
            }

            is UiEvent.AppSelectorOpened -> {
                openAppSelector()
            }

            is UiEvent.AppSelectorAppClicked -> {
                onAppSelectorAppClicked(event.app)
            }

            is UiEvent.AppSelectorAppDeselected -> {
                deselectApp()
            }

            is UiEvent.AppSelectorConfirmed -> {
                confirmAppSelection()
            }

            is UiEvent.AppSelectorClosed -> {
                _appSelectorState.value = null
            }

            is UiEvent.VpnSelected -> {
                appPrefs.setSelectedVpn(event.vpn.key)
                appPrefs.setVpnError(null)
            }

            UiEvent.Refresh -> {
                hasWorkProfileFlow.value = context.hasWorkProfile()
                refreshVpns()
            }
        }
    }

    private suspend fun refreshVpns() = withContext(Dispatchers.IO) {
        val startedBySwitch = appPrefs.getVpnStartedBySwitch()
        vpnsFlow.value = vpnController.getVpns()
        alwaysOnUsersFlow.value = context.userManager().userProfiles
            .map { it.identifier }
            .filter { vpnController.isAlwaysOnSetByUser(it, startedBySwitch) }
            .toSet()
    }

    private suspend fun onSwitchActionSelected(setting: SwitchActionSetting) {
        val action = SwitchButtonAction.entries.toTypedArray().find { it.key == setting.key }
            ?: throw IllegalStateException("Unknown switch button action")
        if (action != SwitchButtonAction.Vpn) {
            turnOffVpnStartedBySwitch()?.let {
                _messages.tryEmit(it)
                return
            }
        }
        selectedSwitchActionFlow.value = setting.key
        SwitchButtonSettingsUtils.setSwitchButtonAction(context, action)
        if (action == SwitchButtonAction.Vpn && appPrefs.getSelectedVpn() == null) {
            vpnsFlow.value.singleOrNull()?.let { appPrefs.setSelectedVpn(it.key) }
        }
    }

    /** Turns off the VPN the switch turned on. Returns the message to show when that did not work. */
    private suspend fun turnOffVpnStartedBySwitch(): Int? = withContext(Dispatchers.IO) {
        val key = appPrefs.getVpnStartedBySwitch() ?: return@withContext null
        val userId = VpnInfo.parseKey(key)?.second
        if (userId != null && vpnController.isPaused(userId)) {
            return@withContext R.string.pref_vpn_change_action_work_profile_paused
        }
        runCatching { vpnController.stop(key) }.onFailure {
            Log.e(TAG, "Could not turn off the VPN the switch turned on", it)
            return@withContext R.string.pref_vpn_change_action_failed
        }
        appPrefs.setVpnStartedBySwitch(null)
        null
    }

    private suspend fun onSoundProfileUpSelected(soundProfile: SoundProfile) {
        appPrefs.setSoundProfileUp(soundProfile)
    }

    private suspend fun onSoundProfileDownSelected(soundProfile: SoundProfile) {
        appPrefs.setSoundProfileDown(soundProfile)
    }

    private suspend fun openAppSelector() {
        _appSelectorState.value = AppSelectorState()

        val apps = withContext(Dispatchers.IO) { context.getLaunchableApps() }
        val savedComponent = appPrefs.getLaunchAppComponent()
        val savedUser = context.getUserForSerial(appPrefs.getLaunchAppUserSerial())
        val savedUserSerial = savedUser?.let { context.userManager().getSerialNumberForUser(it) }
        _appSelectorState.update { state ->
            state?.copy(
                apps = apps,
                selectedApp = apps.find {
                    it.componentName.flattenToString() == savedComponent && it.userSerial == savedUserSerial
                },
            )
        }
    }

    private fun onAppSelectorAppClicked(app: AppInfo) {
        if (_appSelectorState.value?.selectedApp?.id == app.id) {
            deselectApp()
            return
        }
        _appSelectorState.update { state ->
            state?.copy(
                selectedApp = app,
                showConfirmButton = true,
                showEmptyAppSelectedError = false,
            )
        }
    }

    private fun deselectApp() {
        _appSelectorState.update { state ->
            state?.copy(
                selectedApp = null,
                showConfirmButton = false,
                showEmptyAppSelectedError = true,
            )
        }
    }

    private suspend fun confirmAppSelection() {
        val selectedApp = _appSelectorState.value?.selectedApp ?: return
        appPrefs.saveLaunchApp(selectedApp.componentName.flattenToString(), selectedApp.userSerial)
        _appSelectorState.value = null
    }

    companion object {
        private const val TAG = "SwitchButtonSettingsViewModel"

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application =
                    this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as Application
                SwitchButtonSettingsViewModel(
                    application,
                    AppPrefs(application),
                    VpnController(application),
                )
            }
        }
    }
}

data class UiState(
    val switchState: SwitchState,
    val switchButtonActions: List<SwitchActionSetting>,
    val selectedSwitchButtonAction: String,
    val soundProfileOptions: Pair<SoundProfile, SoundProfile>? = null,
    val launchAppName: String? = null,
    val launchAppMode: LaunchAppMode? = null,
    val vpn: VpnUiState = VpnUiState(),
) {
    /** The actions per category, in the order of the categories. */
    val actionGroups: List<SwitchActionGroup> = switchButtonActions.groupedByCategory()
}

data class SwitchActionGroup(
    val category: SwitchActionCategory,
    val actions: List<SwitchActionSetting>,
)

fun List<SwitchActionSetting>.groupedByCategory(): List<SwitchActionGroup> =
    groupBy { it.category }
        .toList()
        .sortedBy { (category, _) -> category.ordinal }
        .map { (category, actions) -> SwitchActionGroup(category, actions) }

data class AppSelectorState(
    val apps: List<AppInfo> = emptyList(),
    val selectedApp: AppInfo? = null,
    val showConfirmButton: Boolean = false,
    val showEmptyAppSelectedError: Boolean = false,
)

data class VpnUiState(
    val vpns: List<VpnInfo> = emptyList(),
    val selectedKey: String? = null,
    val alwaysOnSetByUser: Boolean = false,
    val error: VpnError? = null,
)

data class SwitchActionSetting(
    val key: String,
    @StringRes val titleResId: Int,
    @StringRes val summaryResId: Int?,
    @DrawableRes val iconResId: Int?,
    val category: SwitchActionCategory,
)

sealed class UiEvent {
    data class SwitchActionSelected(val setting: SwitchActionSetting) : UiEvent()
    data class SoundProfileUpSelected(val profile: SoundProfile) : UiEvent()
    data class SoundProfileDownSelected(val profile: SoundProfile) : UiEvent()
    data class LaunchAppModeSelected(val mode: LaunchAppMode) : UiEvent()
    data object AppSelectorOpened : UiEvent()
    data class AppSelectorAppClicked(val app: AppInfo) : UiEvent()
    data object AppSelectorAppDeselected : UiEvent()
    data object AppSelectorConfirmed : UiEvent()
    data object AppSelectorClosed : UiEvent()
    data class VpnSelected(val vpn: VpnInfo) : UiEvent()
    data object Refresh : UiEvent()
}
