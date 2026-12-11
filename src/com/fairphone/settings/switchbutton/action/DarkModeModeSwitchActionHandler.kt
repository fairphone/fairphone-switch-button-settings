/*
 * Copyright (C) 2025 FairPhone B.V.
 *
 * SPDX-FileCopyrightText: 2025. FairPhone B.V.
 *
 * SPDX-License-Identifier: EUPL-1.2
 */

package com.fairphone.settings.switchbutton.action

import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
import com.fairphone.settings.switchbutton.data.model.NightModeSetting
import com.fairphone.settings.switchbutton.data.prefs.AppPrefs
import com.fairphone.settings.switchbutton.util.uiModeManager

/**
 * Switch down turns on the theme the device is not using, switch up brings back the user's own
 * theme setting.
 */
object DarkModeModeSwitchActionHandler : SwitchActionHandler() {

    override suspend fun onSwitchStateUp(context: Context): Result<Unit> = runCatching {
        val uiModeManager = context.uiModeManager()
        // Without a saved mode (switch flipped down by an older version) fall back to light.
        val setting = AppPrefs(context).takeNightModeToRestore()
            ?: NightModeSetting(UiModeManager.MODE_NIGHT_NO, UiModeManager.MODE_NIGHT_CUSTOM_TYPE_SCHEDULE)
        if (setting.nightMode == UiModeManager.MODE_NIGHT_CUSTOM) {
            // setNightMode(MODE_NIGHT_CUSTOM) always picks the custom schedule, not bedtime.
            uiModeManager.setNightModeCustomType(setting.customType)
        } else {
            uiModeManager.nightMode = setting.nightMode
        }
    }

    override suspend fun onSwitchStateDown(context: Context): Result<Unit> = runCatching {
        val uiModeManager = context.uiModeManager()
        val nightMode = uiModeManager.nightMode
        AppPrefs(context).setNightModeToRestore(NightModeSetting(nightMode, uiModeManager.nightModeCustomType))
        uiModeManager.nightMode = if (isDarkThemeActive(context, nightMode)) {
            UiModeManager.MODE_NIGHT_NO
        } else {
            UiModeManager.MODE_NIGHT_YES
        }
    }

    private fun isDarkThemeActive(context: Context, nightMode: Int): Boolean {
        if (nightMode == UiModeManager.MODE_NIGHT_YES) return true
        if (nightMode == UiModeManager.MODE_NIGHT_NO) return false
        // Automatic or scheduled theme: check which one is active right now.
        val uiMode = context.applicationContext.resources.configuration.uiMode
        return uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
    }
}
