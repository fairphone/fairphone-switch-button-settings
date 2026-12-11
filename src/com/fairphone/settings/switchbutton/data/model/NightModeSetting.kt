/*
 * Copyright (C) 2026 FairPhone B.V.
 *
 * SPDX-FileCopyrightText: 2026. FairPhone B.V.
 *
 * SPDX-License-Identifier: EUPL-1.2
 */

package com.fairphone.settings.switchbutton.data.model

/**
 * The user's dark theme setting. [customType] tells a custom schedule and bedtime apart when
 * [nightMode] is custom.
 */
data class NightModeSetting(
    val nightMode: Int,
    val customType: Int,
)
