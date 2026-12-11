/*
 * Copyright (C) 2026 FairPhone B.V.
 *
 * SPDX-FileCopyrightText: 2026. FairPhone B.V.
 *
 * SPDX-License-Identifier: EUPL-1.2
 */

package com.fairphone.settings.switchbutton.util

import android.app.AppOpsManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.NetworkCapabilities
import android.net.VpnManager
import android.os.UserHandle
import android.os.UserManager
import android.security.Credentials
import android.util.Log
import com.android.internal.net.LegacyVpnInfo
import com.android.internal.net.VpnConfig
import com.android.internal.net.VpnProfile
import com.fairphone.settings.switchbutton.data.model.VpnInfo
import com.fairphone.settings.switchbutton.data.model.VpnType
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

data class VpnStatus(
    val userId: Int,
    val alwaysOnPackage: String?,
    val lockdown: Boolean,
    val connectedPackage: String?,
    val legacyKey: String?,
    val legacyState: Int?,
)

class VpnController(private val context: Context) {

    companion object {
        private const val TAG = "VpnController"
        val CONNECT_TIMEOUT = 30.seconds
        private val POLL_INTERVAL = 250.milliseconds

        /** Also finds apps in a paused work profile, whose storage is locked. */
        private const val APP_INFO_FLAGS =
            PackageManager.MATCH_DIRECT_BOOT_AWARE or PackageManager.MATCH_DIRECT_BOOT_UNAWARE
    }

    private val vpnManager = context.getSystemService(VpnManager::class.java)
    private val appOps = context.getSystemService(AppOpsManager::class.java)
    private val userManager = context.userManager()

    /** The VPNs the switch can turn on: like Settings › VPN, minus apps that opt out of always-on. */
    fun getVpns(): List<VpnInfo> = userManager.userProfiles
        .filterNot { userManager.hasUserRestrictionForUser(UserManager.DISALLOW_CONFIG_VPN, it) }
        .flatMap { user -> getAppVpns(user) + getPlatformVpns(user) }

    private fun getAppVpns(user: UserHandle): List<VpnInfo> {
        val ops = appOps.getPackagesForOps(
            arrayOf(AppOpsManager.OPSTR_ACTIVATE_VPN, AppOpsManager.OPSTR_ACTIVATE_PLATFORM_VPN)
        ) ?: return emptyList()
        val packageManager = context.packageManager
        val isWork = userManager.isManagedProfile(user.identifier)
        return ops
            .filter { UserHandle.getUserId(it.uid) == user.identifier }
            .filter { pkg -> pkg.ops.any { it.mode == AppOpsManager.MODE_ALLOWED } }
            .map { it.packageName }
            .distinct()
            .filter { vpnManager.isAlwaysOnVpnPackageSupportedForUser(user.identifier, it) }
            .mapNotNull { packageName ->
                val label = try {
                    packageManager.getApplicationInfoAsUser(packageName, APP_INFO_FLAGS, user.identifier)
                        .loadLabel(packageManager).toString()
                } catch (e: PackageManager.NameNotFoundException) {
                    return@mapNotNull null
                }
                VpnInfo(
                    type = VpnType.APP,
                    id = packageName,
                    name = label,
                    userId = user.identifier,
                    isWorkVpn = isWork,
                )
            }
    }

    private fun getPlatformVpns(user: UserHandle): List<VpnInfo> {
        if (user.identifier != context.userId) return emptyList()
        return getPlatformProfiles().map { profile ->
            VpnInfo(
                type = VpnType.PLATFORM,
                id = profile.key,
                name = profile.name,
                userId = user.identifier,
                isWorkVpn = false,
            )
        }
    }

    private fun getPlatformProfiles(): List<VpnProfile> =
        (vpnManager.listFromVpnProfileStore(Credentials.VPN) ?: emptyArray())
            .mapNotNull { key ->
                vpnManager.getFromVpnProfileStore(Credentials.VPN + key)
                    ?.let { VpnProfile.decode(key, it) }
            }
            .filterNot { VpnProfile.isLegacyType(it.type) }

    fun getStatus(userId: Int): VpnStatus {
        val legacy = if (userId == context.userId) vpnManager.getLegacyVpnInfo(userId) else null
        return VpnStatus(
            userId = userId,
            alwaysOnPackage = vpnManager.getAlwaysOnVpnPackageForUser(userId),
            lockdown = vpnManager.isVpnLockdownEnabled(userId),
            connectedPackage = vpnManager.getVpnConfig(userId)?.user,
            legacyKey = legacy?.key,
            legacyState = legacy?.state,
        )
    }

    fun isPlatformLockdownSet(): Boolean =
        vpnManager.getFromVpnProfileStore(Credentials.LOCKDOWN_VPN) != null

    /**
     * True when the user or an admin made a VPN always-on for [userId]. [switchKey] is the VPN the
     * switch itself made always-on, which does not count.
     */
    fun isAlwaysOnSetByUser(userId: Int, switchKey: String?): Boolean {
        val alwaysOnPackage = vpnManager.getAlwaysOnVpnPackageForUser(userId)
        val setBySwitch = alwaysOnPackage != null &&
            switchKey == VpnInfo.keyOf(VpnType.APP, userId, alwaysOnPackage)
        return (alwaysOnPackage != null && !setBySwitch) ||
            vpnManager.isVpnLockdownEnabled(userId) ||
            (userId == context.userId && isPlatformLockdownSet())
    }

    fun isPaused(userId: Int): Boolean = userManager.isQuietModeEnabled(UserHandle.of(userId))

    private fun hasVpnNetwork(interfaceName: String?): Boolean {
        if (interfaceName == null) return false
        val connectivityManager = context.connectivityManager()
        return connectivityManager.allNetworks.any { network ->
            connectivityManager.getNetworkCapabilities(network)?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true &&
                connectivityManager.getLinkProperties(network)?.interfaceName == interfaceName
        }
    }

    fun isConnected(vpn: VpnInfo): Boolean = isConnected(vpn.type, vpn.userId, vpn.id)

    fun isConnected(key: String): Boolean =
        VpnInfo.parseKey(key)?.let { (type, userId, id) -> isConnected(type, userId, id) } == true

    private fun isConnected(type: VpnType, userId: Int, id: String): Boolean = when (type) {
        VpnType.APP -> vpnManager.getVpnConfig(userId)
            ?.let { it.user == id && hasVpnNetwork(it.interfaze) } == true
        VpnType.PLATFORM -> vpnManager.getLegacyVpnInfo(userId)
            ?.let { it.key == id && it.state == LegacyVpnInfo.STATE_CONNECTED } == true
    }

    private fun hasFailed(vpn: VpnInfo): Boolean = when (vpn.type) {
        VpnType.APP -> false
        VpnType.PLATFORM -> vpnManager.getLegacyVpnInfo(vpn.userId)
            ?.let { it.key == vpn.id && it.state == LegacyVpnInfo.STATE_FAILED } == true
    }

    fun start(vpn: VpnInfo) {
        when (vpn.type) {
            VpnType.APP -> check(vpnManager.setAlwaysOnVpnPackageForUser(vpn.userId, vpn.id, false, null)) {
                "Could not set always-on VPN ${vpn.id}"
            }
            VpnType.PLATFORM -> {
                val profile = getPlatformProfiles().firstOrNull { it.key == vpn.id }
                    ?: error("VPN profile ${vpn.id} not found")
                vpnManager.startLegacyVpn(profile)
            }
        }
    }

    fun stop(vpn: VpnInfo) = stop(vpn.key)

    /** Turns off the VPN with this [VpnInfo.key], if it is still the one the switch turned on. */
    fun stop(key: String) {
        val (type, userId, id) = VpnInfo.parseKey(key) ?: return
        when (type) {
            VpnType.APP -> {
                if (vpnManager.getAlwaysOnVpnPackageForUser(userId) != id ||
                    vpnManager.isVpnLockdownEnabled(userId)
                ) {
                    Log.i(TAG, "Always-on VPN changed since the switch set it, leaving it alone")
                    return
                }
                vpnManager.setAlwaysOnVpnPackageForUser(userId, null, false, null)
                if (vpnManager.getVpnConfig(userId)?.user == id) {
                    vpnManager.prepareVpn(id, VpnConfig.LEGACY_VPN, userId)
                }
            }
            VpnType.PLATFORM -> if (vpnManager.getLegacyVpnInfo(userId)?.key == id) {
                vpnManager.prepareVpn(VpnConfig.LEGACY_VPN, VpnConfig.LEGACY_VPN, userId)
            }
        }
    }

    suspend fun connect(vpn: VpnInfo, timeout: Duration = CONNECT_TIMEOUT): Result<Unit> {
        val started = System.currentTimeMillis()
        try {
            start(vpn)
        } catch (e: Exception) {
            Log.e(TAG, "Could not start ${vpn.type} ${vpn.id}", e)
            return Result.failure(e)
        }
        val connected = withTimeoutOrNull(timeout) {
            while (!isConnected(vpn) && !hasFailed(vpn)) delay(POLL_INTERVAL)
            isConnected(vpn)
        }
        val elapsed = System.currentTimeMillis() - started
        Log.i(TAG, "connect ${vpn.type} ${vpn.id}: connected=$connected after ${elapsed}ms, ${getStatus(vpn.userId)}")
        if (connected == true) return Result.success(Unit)
        stop(vpn)
        return Result.failure(IllegalStateException(if (connected == null) "VPN connect timeout" else "VPN connect failed"))
    }
}
