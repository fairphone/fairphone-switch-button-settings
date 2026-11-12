/*
 * Copyright (C) 2026 FairPhone B.V.
 *
 * SPDX-FileCopyrightText: 2026. FairPhone B.V.
 *
 * SPDX-License-Identifier: EUPL-1.2
 */

package com.fairphone.settings.switchbutton.data.model

import com.fairphone.settings.switchbutton.R

/** Stored by name in AppPrefs: never rename or remove an entry. */
enum class LaunchAppMode(val titleResId: Int) {
    EVERY_MOVEMENT(R.string.launch_app_mode_every_movement),
    ON_ONLY(R.string.launch_app_mode_on_only),
    KIOSK(R.string.launch_app_mode_kiosk),
}

val LaunchAppModes: List<LaunchAppMode> = listOf(
    LaunchAppMode.EVERY_MOVEMENT,
    LaunchAppMode.ON_ONLY,
    LaunchAppMode.KIOSK,
)
