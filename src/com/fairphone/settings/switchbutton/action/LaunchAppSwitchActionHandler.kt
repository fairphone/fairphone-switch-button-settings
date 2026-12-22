/*
 * Copyright (C) 2026 FairPhone B.V.
 *
 * SPDX-FileCopyrightText: 2026. FairPhone B.V.
 *
 * SPDX-License-Identifier: EUPL-1.2
 */

package com.fairphone.settings.switchbutton.action

import android.content.Context
import com.fairphone.settings.switchbutton.data.model.LaunchAppMode
import com.fairphone.settings.switchbutton.data.prefs.AppPrefs
import com.fairphone.settings.switchbutton.util.LaunchAppService
import kotlinx.coroutines.flow.first

object LaunchAppSwitchActionHandler : SwitchActionHandler() {

    override suspend fun onSwitchStateUp(context: Context): Result<Unit> = handleSwitchUp(context)

    override suspend fun onSwitchStateDown(context: Context): Result<Unit> = handleSwitchDown(context)

    private suspend fun handleSwitchUp(context: Context): Result<Unit> {
        val launchAppService = LaunchAppService()
        val stopped = launchAppService.stopKiosk(context).getOrElse { return Result.failure(it) }
        if (stopped) {
            return Result.success(Unit)
        }
        return when (AppPrefs(context).getLaunchAppModeFlow().first()) {
            LaunchAppMode.EVERY_MOVEMENT -> launchAppService.launchApp(context, kiosk = false)
            LaunchAppMode.ON_ONLY,
            LaunchAppMode.KIOSK -> Result.success(Unit)
        }
    }

    private suspend fun handleSwitchDown(context: Context): Result<Unit> {
        val launchAppService = LaunchAppService()
        return when (AppPrefs(context).getLaunchAppModeFlow().first()) {
            LaunchAppMode.EVERY_MOVEMENT,
            LaunchAppMode.ON_ONLY -> launchAppService.launchApp(context, kiosk = false)
            LaunchAppMode.KIOSK -> launchAppService.launchApp(context, kiosk = true)
        }
    }
}
