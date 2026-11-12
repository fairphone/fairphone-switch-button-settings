/*
 * Copyright (C) 2025 FairPhone B.V.
 *
 * SPDX-FileCopyrightText: 2025. FairPhone B.V.
 *
 * SPDX-License-Identifier: EUPL-1.2
 */

package com.fairphone.settings.switchbutton.data.model

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.fairphone.settings.switchbutton.R
import com.fairphone.settings.switchbutton.action.BlueLightFilterSwitchActionHandler
import com.fairphone.settings.switchbutton.action.DarkModeModeSwitchActionHandler
import com.fairphone.settings.switchbutton.action.DoNotDisturbSwitchActionHandler
import com.fairphone.settings.switchbutton.action.FairphoneMomentsSwitchActionHandler
import com.fairphone.settings.switchbutton.action.FlightModeSwitchActionHandler
import com.fairphone.settings.switchbutton.action.LaunchAppSwitchActionHandler
import com.fairphone.settings.switchbutton.action.NfcSwitchActionHandler
import com.fairphone.settings.switchbutton.action.PowerSaverModeSwitchActionHandler
import com.fairphone.settings.switchbutton.action.SoundProfilesSwitchActionHandler
import com.fairphone.settings.switchbutton.action.SwitchActionHandler
import com.fairphone.settings.switchbutton.action.TorchLightSwitchActionHandler
import com.fairphone.settings.switchbutton.action.VpnSwitchActionHandler
import com.fairphone.settings.switchbutton.action.WorkProfileSwitchActionHandler
import com.fairphone.settings.switchbutton.action.emptyActionHandler

const val KEY_SWITCH_SETTING_DO_NOT_DISTURB = "setting_switch_do_not_disturb"
const val KEY_SWITCH_SETTING_FLIGHT_MODE = "setting_switch_flight_mode"
const val KEY_SWITCH_SETTING_TORCH_LIGHT = "setting_switch_torch_light"
const val KEY_SWITCH_SETTING_DARK_MODE = "setting_switch_dark_mode"
const val KEY_SWITCH_SETTING_POWER_SAVER = "setting_switch_power_saver"
const val KEY_SWITCH_SETTING_DO_NOTHING = "setting_switch_do_nothing"
const val KEY_SWITCH_SETTING_FAIRPHONE_MOMENTS = "setting_switch_fairphone_moments"
const val KEY_SWITCH_SETTING_WORK_PROFILE = "setting_switch_work_profile"
const val KEY_SWITCH_SETTING_SOUND_PROFILES = "setting_switch_sound_profiles"
const val KEY_SWITCH_SETTING_BLUE_LIGHT_FILTER = "setting_switch_blue_light_filter"
const val KEY_SWITCH_SETTING_LAUNCH_APP = "setting_switch_launch_app"
const val KEY_SWITCH_SETTING_NFC = "setting_switch_nfc"
const val KEY_SWITCH_SETTING_VPN = "setting_switch_vpn"

enum class SwitchButtonAction(
    val key: String,
    @StringRes val titleResId: Int,
    @StringRes val summaryResId: Int,
    @DrawableRes val iconResId: Int?,
    val category: SwitchActionCategory,
    val settingValue: Int,
    val actionHandler: SwitchActionHandler,
) {
    FairphoneMoments(
        key = KEY_SWITCH_SETTING_FAIRPHONE_MOMENTS,
        titleResId = R.string.pref_title_digital_detox,
        summaryResId = R.string.pref_summary_digital_detox,
        iconResId = null,
        category = SwitchActionCategory.Fairphone,
        settingValue = 1,
        actionHandler = FairphoneMomentsSwitchActionHandler,
    ),

    DoNotDisturb(
        key = KEY_SWITCH_SETTING_DO_NOT_DISTURB,
        titleResId = R.string.pref_title_do_not_disturb,
        summaryResId = R.string.pref_summary_do_not_disturb,
        iconResId = R.drawable.ic_do_not_disturb_on,
        category = SwitchActionCategory.Quiet,
        settingValue = 2,
        actionHandler = DoNotDisturbSwitchActionHandler,
    ),

    FlightMode(
        key = KEY_SWITCH_SETTING_FLIGHT_MODE,
        titleResId = R.string.pref_title_flight_mode,
        summaryResId = R.string.pref_summary_flight_mode,
        iconResId = R.drawable.ic_airplanemode_active,
        category = SwitchActionCategory.Quiet,
        settingValue = 3,
        actionHandler = FlightModeSwitchActionHandler,
    ),

    TorchLight(
        key = KEY_SWITCH_SETTING_TORCH_LIGHT,
        titleResId = R.string.pref_title_torch_light,
        summaryResId = R.string.pref_summary_torch_light,
        iconResId = R.drawable.ic_flashlight_on,
        category = SwitchActionCategory.ScreenAndPower,
        settingValue = 4,
        actionHandler = TorchLightSwitchActionHandler,
    ),

    DarkMode(
        key = KEY_SWITCH_SETTING_DARK_MODE,
        titleResId = R.string.pref_title_dark_mode,
        summaryResId = R.string.pref_summary_dark_mode,
        iconResId = R.drawable.ic_dark_mode,
        category = SwitchActionCategory.ScreenAndPower,
        settingValue = 5,
        actionHandler = DarkModeModeSwitchActionHandler,
    ),

    PowerSaver(
        key = KEY_SWITCH_SETTING_POWER_SAVER,
        titleResId = R.string.pref_title_battery_saver_mode,
        summaryResId = R.string.pref_summary_battery_saver_mode,
        iconResId = R.drawable.ic_battery_saver,
        category = SwitchActionCategory.ScreenAndPower,
        settingValue = 6,
        actionHandler = PowerSaverModeSwitchActionHandler,
    ),

    WorkProfile(
        key = KEY_SWITCH_SETTING_WORK_PROFILE,
        titleResId = R.string.pref_title_work_profile,
        summaryResId = R.string.pref_summary_work_profile,
        iconResId = R.drawable.ic_work,
        category = SwitchActionCategory.Quiet,
        settingValue = 7,
        actionHandler = WorkProfileSwitchActionHandler,
    ),

    DoNothing(
        key = KEY_SWITCH_SETTING_DO_NOTHING,
        titleResId = R.string.pref_title_do_nothing,
        summaryResId = R.string.pref_summary_do_nothing,
        iconResId = R.drawable.ic_block,
        category = SwitchActionCategory.Other,
        settingValue = 8,
        actionHandler = emptyActionHandler
    ),

    SoundProfiles(
        key = KEY_SWITCH_SETTING_SOUND_PROFILES,
        titleResId = R.string.pref_title_sound_profiles,
        summaryResId = R.string.pref_summary_sound_profiles,
        iconResId = R.drawable.ic_vibration,
        category = SwitchActionCategory.Quiet,
        settingValue = 9,
        actionHandler = SoundProfilesSwitchActionHandler,
    ),

    BlueLightFilter(
        key = KEY_SWITCH_SETTING_BLUE_LIGHT_FILTER,
        titleResId = R.string.pref_title_blue_light_filter,
        summaryResId = R.string.pref_summary_blue_light_filter,
        iconResId = R.drawable.ic_nightlight,
        category = SwitchActionCategory.ScreenAndPower,
        settingValue = 10,
        actionHandler = BlueLightFilterSwitchActionHandler,
    ),

    LaunchApp(
        key = KEY_SWITCH_SETTING_LAUNCH_APP,
        titleResId = R.string.pref_title_launch_app,
        summaryResId = R.string.pref_summary_launch_app,
        iconResId = R.drawable.ic_apps,
        category = SwitchActionCategory.Other,
        settingValue = 11,
        actionHandler = LaunchAppSwitchActionHandler,
    ),

    Nfc(
        key = KEY_SWITCH_SETTING_NFC,
        titleResId = R.string.pref_title_nfc,
        summaryResId = R.string.pref_summary_nfc,
        iconResId = R.drawable.ic_nfc,
        category = SwitchActionCategory.ScreenAndPower,
        settingValue = 12,
        actionHandler = NfcSwitchActionHandler,
    ),

    Vpn(
        key = KEY_SWITCH_SETTING_VPN,
        titleResId = R.string.pref_title_vpn,
        summaryResId = R.string.pref_summary_vpn,
        iconResId = R.drawable.ic_vpn_key,
        category = SwitchActionCategory.Other,
        settingValue = 13,
        actionHandler = VpnSwitchActionHandler,
    ),
    ;

    companion object {
        fun fromSettingValue(value: Int): SwitchButtonAction? = when (value) {
            1 -> FairphoneMoments
            2 -> DoNotDisturb
            3 -> FlightMode
            4 -> TorchLight
            5 -> DarkMode
            6 -> PowerSaver
            7 -> WorkProfile
            8 -> DoNothing
            9 -> SoundProfiles
            10 -> BlueLightFilter
            11 -> LaunchApp
            12 -> Nfc
            13 -> Vpn
            else -> null
        }
    }
}

val SwitchButtonActions: List<SwitchButtonAction> = listOf(
    SwitchButtonAction.DoNotDisturb,
    SwitchButtonAction.SoundProfiles,
    SwitchButtonAction.FlightMode,
    SwitchButtonAction.WorkProfile,
    SwitchButtonAction.TorchLight,
    SwitchButtonAction.DarkMode,
    SwitchButtonAction.BlueLightFilter,
    SwitchButtonAction.PowerSaver,
    SwitchButtonAction.LaunchApp,
    SwitchButtonAction.Nfc,
    SwitchButtonAction.Vpn,
    SwitchButtonAction.DoNothing,
)

val SwitchButtonActionsFairphoneSprings: List<SwitchButtonAction> =
    listOf(SwitchButtonAction.FairphoneMoments) + SwitchButtonActions
