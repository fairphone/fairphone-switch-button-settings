/*
 * Copyright (C) 2026 FairPhone B.V.
 *
 * SPDX-FileCopyrightText: 2026. FairPhone B.V.
 *
 * SPDX-License-Identifier: EUPL-1.2
 */

package com.fairphone.settings.switchbutton.data.model

enum class VpnType {
    /** A VpnService app, or an app that provisioned a platform profile. */
    APP,

    /** A profile added in Settings › Network › VPN. */
    PLATFORM,
}

data class VpnInfo(
    val type: VpnType,
    /** Package name for [VpnType.APP], profile key for [VpnType.PLATFORM]. */
    val id: String,
    val name: String,
    val userId: Int,
    val isWorkVpn: Boolean,
) {
    /** Persisted in AppPrefs: never change the format. */
    val key: String get() = keyOf(type, userId, id)

    companion object {
        fun keyOf(type: VpnType, userId: Int, id: String): String = "${type.name}|$userId|$id"

        /** Splits a [key] into type, user id and id, or returns null when it is malformed. */
        fun parseKey(key: String): Triple<VpnType, Int, String>? {
            val parts = key.split('|', limit = 3).takeIf { it.size == 3 } ?: return null
            val type = VpnType.entries.firstOrNull { it.name == parts[0] } ?: return null
            val userId = parts[1].toIntOrNull() ?: return null
            return Triple(type, userId, parts[2])
        }
    }
}
