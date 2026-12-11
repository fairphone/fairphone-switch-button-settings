/*
 * Copyright (C) 2026 FairPhone B.V.
 *
 * SPDX-FileCopyrightText: 2026. FairPhone B.V.
 *
 * SPDX-License-Identifier: EUPL-1.2
 */

package com.fairphone.settings.switchbutton.action

import android.content.Context
import android.util.Log
import com.fairphone.settings.switchbutton.data.model.SwitchState
import com.fairphone.settings.switchbutton.data.model.VpnError
import com.fairphone.settings.switchbutton.data.model.VpnInfo
import com.fairphone.settings.switchbutton.data.model.VpnType
import com.fairphone.settings.switchbutton.data.prefs.AppPrefs
import com.fairphone.settings.switchbutton.util.VpnController

/**
 * Switch down turns on the selected VPN, switch up turns off the VPN the switch turned on. A VPN
 * the user turned on or made always-on is left alone.
 */
object VpnSwitchActionHandler : SwitchActionHandler() {

    private const val TAG = "VpnSwitchActionHandler"

    override suspend fun shouldRunAgain(context: Context, state: SwitchState): Boolean {
        if (state != SwitchState.DOWN) return false
        val key = AppPrefs(context).getVpnStartedBySwitch() ?: return false
        if (VpnInfo.parseKey(key)?.first != VpnType.PLATFORM) return false
        val connected = runCatching { VpnController(context).isConnected(key) }
            .onFailure { Log.e(TAG, "Could not check the VPN after the switch event", it) }
            .getOrDefault(true)
        if (!connected) Log.i(TAG, "The built-in VPN the switch turned on is off, turning it on again")
        return !connected
    }

    override suspend fun onSwitchStateDown(context: Context): Result<Unit> = turnOnSelectedVpn(context)

    override suspend fun onSwitchStateUp(context: Context): Result<Unit> = turnOffVpnStartedBySwitch(context)

    private suspend fun turnOnSelectedVpn(context: Context): Result<Unit> {
        val controller = VpnController(context)
        val prefs = AppPrefs(context)
        prefs.setVpnError(null)

        val vpn = findSelectedVpn(controller, prefs).getOrElse { return fail(prefs, it) }
        if (controller.isAlwaysOnSetByUser(vpn.userId, prefs.getVpnStartedBySwitch())) {
            Log.i(TAG, "An always-on VPN is set by the user, leaving it alone")
            return Result.success(Unit)
        }
        if (controller.isConnected(vpn)) {
            Log.i(TAG, "The selected VPN is already on")
            return Result.success(Unit)
        }

        // Saved before starting, so switch up can still turn the VPN off if the app dies meanwhile.
        prefs.setVpnStartedBySwitch(vpn.key)
        return controller.connect(vpn).onFailure {
            prefs.setVpnStartedBySwitch(null)
            prefs.setVpnError(VpnError.CONNECT_FAILED)
        }
    }

    private suspend fun turnOffVpnStartedBySwitch(context: Context): Result<Unit> {
        val controller = VpnController(context)
        val prefs = AppPrefs(context)
        prefs.setVpnError(null)

        val key = prefs.getVpnStartedBySwitch() ?: return Result.success(Unit)
        val userId = VpnInfo.parseKey(key)?.second
        if (userId != null && controller.isPaused(userId)) {
            // Always-on cannot be reset while the profile is stopped; keep the key to retry later.
            return fail(prefs, VpnException(VpnError.WORK_PROFILE_PAUSED))
        }
        controller.stop(key)
        prefs.setVpnStartedBySwitch(null)
        return Result.success(Unit)
    }

    /**
     * The selected VPN. With nothing selected yet and exactly one VPN, that one is selected; a
     * selected VPN that is gone is never replaced by another one, which might be a work VPN.
     */
    private suspend fun findSelectedVpn(controller: VpnController, prefs: AppPrefs): Result<VpnInfo> {
        val selected = prefs.getSelectedVpn()
        val userId = selected?.let { VpnInfo.parseKey(it)?.second }
        if (userId != null && controller.isPaused(userId)) {
            return Result.failure(VpnException(VpnError.WORK_PROFILE_PAUSED))
        }
        val vpns = controller.getVpns()
        val vpn = if (selected == null) {
            vpns.singleOrNull()?.also { prefs.setSelectedVpn(it.key) }
        } else {
            vpns.firstOrNull { it.key == selected }
        }
        return vpn?.let { Result.success(it) } ?: Result.failure(VpnException(VpnError.VPN_NOT_FOUND))
    }

    private suspend fun fail(prefs: AppPrefs, e: Throwable): Result<Unit> {
        prefs.setVpnError((e as? VpnException)?.error ?: VpnError.CONNECT_FAILED)
        return Result.failure(e)
    }

    private class VpnException(val error: VpnError) : IllegalStateException(error.name)
}
