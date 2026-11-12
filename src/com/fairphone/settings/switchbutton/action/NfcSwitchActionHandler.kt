/*
 * Copyright (C) 2026 FairPhone B.V.
 *
 * SPDX-FileCopyrightText: 2026. FairPhone B.V.
 *
 * SPDX-License-Identifier: EUPL-1.2
 */

package com.fairphone.settings.switchbutton.action

import android.annotation.SuppressLint
import android.content.Context
import android.nfc.NfcAdapter
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

object NfcSwitchActionHandler : SwitchActionHandler() {

    private const val REQUEST_ATTEMPTS = 3
    private val RETRY_DELAY = 1.seconds
    private val STATE_TIMEOUT = 5.seconds
    private val POLL_INTERVAL = 100.milliseconds

    override suspend fun onSwitchStateUp(context: Context): Result<Unit> {
        return setNfcEnabled(context, enabled = false)
    }

    override suspend fun onSwitchStateDown(context: Context): Result<Unit> {
        return setNfcEnabled(context, enabled = true)
    }

    @SuppressLint("MissingPermission")
    private suspend fun setNfcEnabled(context: Context, enabled: Boolean): Result<Unit> {
        val nfcAdapter = NfcAdapter.getDefaultAdapter(context)
            ?: return Result.failure(Exception("NFC is not available on this device"))
        val action = if (enabled) "enable" else "disable"

        for (attempt in 1..REQUEST_ATTEMPTS) {
            val accepted = if (enabled) nfcAdapter.enable() else nfcAdapter.disable()
            if (accepted) break
            if (attempt == REQUEST_ATTEMPTS) {
                return Result.failure(Exception("Could not $action NFC"))
            }
            delay(RETRY_DELAY)
        }

        val reached = withTimeoutOrNull(STATE_TIMEOUT) {
            while (nfcAdapter.isEnabled != enabled) delay(POLL_INTERVAL)
        } != null
        if (!reached) {
            return Result.failure(Exception("NFC did not turn ${if (enabled) "on" else "off"} in time"))
        }
        return Result.success(Unit)
    }
}
