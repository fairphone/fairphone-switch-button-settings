/*
 * Copyright (C) 2026 FairPhone B.V.
 *
 * SPDX-FileCopyrightText: 2026. FairPhone B.V.
 *
 * SPDX-License-Identifier: EUPL-1.2
 */

package com.fairphone.settings.switchbutton.data.model

/** Why the VPN action failed; persisted by name in AppPrefs and shown in the settings screen. */
enum class VpnError {
    /** No VPN is selected, or the selected VPN no longer exists. */
    VPN_NOT_FOUND,

    /** The selected VPN belongs to the work profile, which is paused. */
    WORK_PROFILE_PAUSED,

    /** The VPN did not come up within the timeout, or failed to start. */
    CONNECT_FAILED,
}
