/*
 * Copyright (C) 2025 FairPhone B.V.
 *
 * SPDX-FileCopyrightText: 2025. FairPhone B.V.
 *
 * SPDX-License-Identifier: EUPL-1.2
 */

package com.fairphone.settings.switchbutton.data.prefs

import android.app.UiModeManager
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.fairphone.settings.switchbutton.data.model.LaunchAppMode
import com.fairphone.settings.switchbutton.data.model.NightModeSetting
import com.fairphone.settings.switchbutton.data.model.SoundProfile
import com.fairphone.settings.switchbutton.data.model.SwitchState
import com.fairphone.settings.switchbutton.data.model.VpnError
import com.fairphone.settings.switchbutton.util.Constants
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

const val APP_PREFS_DATASTORE = "app_prefs"
val Context.appPrefs: DataStore<Preferences> by preferencesDataStore(
    name = APP_PREFS_DATASTORE,
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() }
)

class AppPrefs(context: Context) {

    private val dataStore: DataStore<Preferences> = context.appPrefs

    companion object {
        private val DEFAULT_SWITCH_STATE = SwitchState.UP
        private val KEY_SWITCH_STATE = stringPreferencesKey("switch_state")
        private val PREF_KEY_DEFAULT_HOME_APP = stringPreferencesKey("default_home_app")
        private val KEY_SOUND_PROFILE_UP = stringPreferencesKey("sound_profile_up")
        private val KEY_SOUND_PROFILE_DOWN = stringPreferencesKey("sound_profile_down")
        private val DEFAULT_SOUND_PROFILE_UP = SoundProfile.RING_AND_VIBRATE
        private val DEFAULT_SOUND_PROFILE_DOWN = SoundProfile.VIBRATE
        private val KEY_LAUNCH_APP_COMPONENT = stringPreferencesKey("launch_app_component")
        private val KEY_LAUNCH_APP_USER_SERIAL = longPreferencesKey("launch_app_user_serial")
        private val KEY_LAUNCH_APP_MODE = stringPreferencesKey("launch_app_mode")
        private val DEFAULT_LAUNCH_APP_MODE = LaunchAppMode.EVERY_MOVEMENT
        private val KEY_LAUNCH_APP_PINNED_TASK = intPreferencesKey("launch_app_pinned_task")
        private val KEY_VPN_SELECTED = stringPreferencesKey("vpn_selected")
        private val KEY_VPN_STARTED_BY_SWITCH = stringPreferencesKey("vpn_started_by_switch")
        private val KEY_VPN_ERROR = stringPreferencesKey("vpn_error")
        private val KEY_NIGHT_MODE_TO_RESTORE = intPreferencesKey("night_mode_to_restore")
        private val KEY_NIGHT_MODE_CUSTOM_TYPE_TO_RESTORE = intPreferencesKey("night_mode_custom_type_to_restore")
    }

    fun getLastKnownSwitchStateFlow(): Flow<SwitchState> {
        return dataStore.data.map { prefs ->
            safeEnumValueOf(prefs[KEY_SWITCH_STATE], DEFAULT_SWITCH_STATE)
        }
    }

    suspend fun setLastKnownSwitchState(state: SwitchState) {
        dataStore.edit { prefs ->
            prefs[KEY_SWITCH_STATE] = state.name
        }
    }

    /**
     * Get the saved default home app package name.
     */
    suspend fun getSavedHomeApp(): String {
        return dataStore.data.map { prefs ->
            prefs[PREF_KEY_DEFAULT_HOME_APP] ?: Constants.STOCK_ANDROID_LAUNCHER_PACKAGE_NAME
        }.first()
    }

    /**
     * Save the default home app package name.
     */
    suspend fun saveDefaultHomeApp(packageName: String) {
        dataStore.edit { prefs ->
            prefs[PREF_KEY_DEFAULT_HOME_APP] = packageName
        }
    }

    fun getSoundProfileUpFlow(): Flow<SoundProfile> {
        return dataStore.data.map { prefs ->
            safeEnumValueOf(prefs[KEY_SOUND_PROFILE_UP], DEFAULT_SOUND_PROFILE_UP)
        }
    }

    suspend fun setSoundProfileUp(profile: SoundProfile) {
        dataStore.edit { prefs ->
            prefs[KEY_SOUND_PROFILE_UP] = profile.name
        }
    }

    fun getSoundProfileDownFlow(): Flow<SoundProfile> {
        return dataStore.data.map { prefs ->
            safeEnumValueOf(prefs[KEY_SOUND_PROFILE_DOWN], DEFAULT_SOUND_PROFILE_DOWN)
        }
    }

    suspend fun setSoundProfileDown(profile: SoundProfile) {
        dataStore.edit { prefs ->
            prefs[KEY_SOUND_PROFILE_DOWN] = profile.name
        }
    }

    suspend fun getLaunchAppComponent(): String? {
        return getLaunchAppComponentFlow().first()
    }

    fun getLaunchAppComponentFlow(): Flow<String?> {
        return dataStore.data.map { prefs -> prefs[KEY_LAUNCH_APP_COMPONENT] }
    }

    suspend fun getLaunchAppUserSerial(): Long? {
        return getLaunchAppUserSerialFlow().first()
    }

    fun getLaunchAppUserSerialFlow(): Flow<Long?> {
        return dataStore.data.map { prefs -> prefs[KEY_LAUNCH_APP_USER_SERIAL] }
    }

    suspend fun saveLaunchApp(component: String, userSerial: Long) {
        dataStore.edit { prefs ->
            prefs[KEY_LAUNCH_APP_COMPONENT] = component
            prefs[KEY_LAUNCH_APP_USER_SERIAL] = userSerial
        }
    }

    fun getLaunchAppModeFlow(): Flow<LaunchAppMode> {
        return dataStore.data.map { prefs ->
            safeEnumValueOf(prefs[KEY_LAUNCH_APP_MODE], DEFAULT_LAUNCH_APP_MODE)
        }
    }

    suspend fun setLaunchAppMode(mode: LaunchAppMode) {
        dataStore.edit { prefs ->
            prefs[KEY_LAUNCH_APP_MODE] = mode.name
        }
    }

    suspend fun getLaunchAppPinnedTask(): Int? = dataStore.data.map { it[KEY_LAUNCH_APP_PINNED_TASK] }.first()

    suspend fun setLaunchAppPinnedTask(taskId: Int?) {
        dataStore.edit { prefs ->
            if (taskId == null) prefs.remove(KEY_LAUNCH_APP_PINNED_TASK) else prefs[KEY_LAUNCH_APP_PINNED_TASK] = taskId
        }
    }

    fun getSelectedVpnFlow(): Flow<String?> = dataStore.data.map { it[KEY_VPN_SELECTED] }

    suspend fun getSelectedVpn(): String? = getSelectedVpnFlow().first()

    suspend fun setSelectedVpn(key: String) {
        dataStore.edit { prefs -> prefs[KEY_VPN_SELECTED] = key }
    }

    /** Key of the VPN the switch turned on; a VPN turned on by anyone else is never turned off. */
    fun getVpnStartedBySwitchFlow(): Flow<String?> = dataStore.data.map { it[KEY_VPN_STARTED_BY_SWITCH] }

    suspend fun getVpnStartedBySwitch(): String? = getVpnStartedBySwitchFlow().first()

    suspend fun setVpnStartedBySwitch(key: String?) {
        dataStore.edit { prefs ->
            if (key == null) prefs.remove(KEY_VPN_STARTED_BY_SWITCH) else prefs[KEY_VPN_STARTED_BY_SWITCH] = key
        }
    }

    fun getVpnErrorFlow(): Flow<VpnError?> = dataStore.data.map { prefs ->
        prefs[KEY_VPN_ERROR]?.let { name -> VpnError.entries.firstOrNull { it.name == name } }
    }

    suspend fun setVpnError(error: VpnError?) {
        dataStore.edit { prefs ->
            if (error == null) prefs.remove(KEY_VPN_ERROR) else prefs[KEY_VPN_ERROR] = error.name
        }
    }

    /**
     * Returns and clears the night mode that was active before the switch was flipped down.
     */
    suspend fun takeNightModeToRestore(): NightModeSetting? {
        var setting: NightModeSetting? = null
        dataStore.edit { prefs ->
            setting = prefs[KEY_NIGHT_MODE_TO_RESTORE]?.let { nightMode ->
                NightModeSetting(
                    nightMode = nightMode,
                    customType = prefs[KEY_NIGHT_MODE_CUSTOM_TYPE_TO_RESTORE]
                        ?: UiModeManager.MODE_NIGHT_CUSTOM_TYPE_SCHEDULE,
                )
            }
            prefs.remove(KEY_NIGHT_MODE_TO_RESTORE)
            prefs.remove(KEY_NIGHT_MODE_CUSTOM_TYPE_TO_RESTORE)
        }
        return setting
    }

    suspend fun setNightModeToRestore(setting: NightModeSetting) {
        dataStore.edit { prefs ->
            prefs[KEY_NIGHT_MODE_TO_RESTORE] = setting.nightMode
            prefs[KEY_NIGHT_MODE_CUSTOM_TYPE_TO_RESTORE] = setting.customType
        }
    }
}

/**
 * Safely parses an enum string name, returning [default] if null or invalid.
 */
inline fun <reified T : Enum<T>> safeEnumValueOf(name: String?, default: T): T {
    if (name == null) return default
    return runCatching { enumValueOf<T>(name) }.getOrDefault(default)
}
