/*
 * Copyright (C) 2026 FairPhone B.V.
 *
 * SPDX-FileCopyrightText: 2026. FairPhone B.V.
 *
 * SPDX-License-Identifier: EUPL-1.2
 */

package com.fairphone.settings.switchbutton.data.model

import androidx.annotation.StringRes
import com.fairphone.settings.switchbutton.R

enum class SwitchActionCategory(@StringRes val titleResId: Int?) {
    Fairphone(R.string.section_fairphone),
    Quiet(R.string.section_quiet),
    ScreenAndPower(R.string.section_screen_and_power),

    Other(null),
}
