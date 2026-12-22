/*
 * Copyright (C) 2026 FairPhone B.V.
 *
 * SPDX-FileCopyrightText: 2026. FairPhone B.V.
 *
 * SPDX-License-Identifier: EUPL-1.2
 */

package com.fairphone.settings.switchbutton.util

import android.app.ActivityManager
import android.app.ActivityTaskManager
import android.app.TaskStackListener
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.IPowerManager
import android.os.ServiceManager
import android.os.SystemClock
import android.os.UserHandle
import android.util.Log
import android.view.WindowManagerGlobal
import com.android.internal.policy.IKeyguardDismissCallback
import com.fairphone.settings.switchbutton.data.prefs.AppPrefs
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull

class LaunchAppService {

    companion object {
        private const val UNLOCK_TIMEOUT_MS = 60_000L
        private const val TASK_ID_TIMEOUT_MS = 5_000L
        private const val LOCK_TASK_TIMEOUT_MS = 2_000L
        private const val LOCK_TASK_POLL_INTERVAL_MS = 100L

        // PowerManager.WAKE_REASON_APPLICATION, hidden in the public SDK.
        private const val WAKE_REASON_APPLICATION = 2
    }

    /** Unpins and closes the task the switch pinned. Returns false when it was no longer pinned. */
    suspend fun stopKiosk(context: Context): Result<Boolean> = runCatching {
        val appPrefs = AppPrefs(context)
        val pinnedTaskId = appPrefs.getLaunchAppPinnedTask() ?: return@runCatching false

        val activityTaskManager = ActivityTaskManager.getService()
        val frontTaskId = ActivityTaskManager.getInstance().getTasks(1).firstOrNull()?.taskId
        if (activityTaskManager.lockTaskModeState != ActivityManager.LOCK_TASK_MODE_PINNED ||
            frontTaskId != pinnedTaskId
        ) {
            Log.d(Constants.LOG_TAG, "Task $pinnedTaskId is no longer pinned")
            appPrefs.setLaunchAppPinnedTask(null)
            return@runCatching false
        }
        Log.d(Constants.LOG_TAG, "Stopping kiosk and closing task $pinnedTaskId")
        activityTaskManager.stopSystemLockTaskMode()
        check(awaitLockTaskModeState(ActivityManager.LOCK_TASK_MODE_NONE)) {
            "Could not unpin task $pinnedTaskId"
        }
        activityTaskManager.removeTask(pinnedTaskId)
        appPrefs.setLaunchAppPinnedTask(null)
        true
    }

    suspend fun launchApp(context: Context, kiosk: Boolean): Result<Unit> {
        val appPrefs = AppPrefs(context)
        val component = appPrefs.getLaunchAppComponent()?.let(ComponentName::unflattenFromString)
            ?: return Result.failure(Exception("No app to launch selected"))
        val user = context.getUserForSerial(appPrefs.getLaunchAppUserSerial())
            ?: return Result.failure(Exception("User of app to launch not found"))
        if (context.userManager().isQuietModeEnabled(user)) {
            return Result.failure(Exception("Work profile of app to launch is paused"))
        }
        if (context.launcherApps().resolveActivity(Intent().setComponent(component), user) == null) {
            return Result.failure(Exception("App to launch is not installed"))
        }

        if (!dismissKeyguardAsync(context)) {
            return Result.failure(Exception("Device was not unlocked"))
        }

        if (!kiosk) {
            startMainActivity(context, component, user)
            return Result.success(Unit)
        }

        val activityTaskManager = ActivityTaskManager.getService()
        if (activityTaskManager.lockTaskModeState != ActivityManager.LOCK_TASK_MODE_NONE) {
            return if (findFrontTask(component, user) != null) {
                Result.success(Unit)
            } else {
                Result.failure(Exception("Another app is pinned"))
            }
        }

        val taskId = startMainActivityAndGetTaskId(context, component, user)
            ?: return Result.failure(Exception("Could not find task of $component"))
        Log.d(Constants.LOG_TAG, "Pinning task $taskId")
        appPrefs.setLaunchAppPinnedTask(taskId)
        activityTaskManager.startSystemLockTaskMode(taskId)
        if (!awaitLockTaskModeState(ActivityManager.LOCK_TASK_MODE_PINNED)) {
            appPrefs.setLaunchAppPinnedTask(null)
            return Result.failure(Exception("Could not pin task $taskId"))
        }
        return Result.success(Unit)
    }

    private fun startMainActivity(context: Context, component: ComponentName, user: UserHandle) {
        Log.d(Constants.LOG_TAG, "Launching $component for $user")
        context.launcherApps().startMainActivity(component, user, null, null)
    }

    private suspend fun startMainActivityAndGetTaskId(
        context: Context,
        component: ComponentName,
        user: UserHandle,
    ): Int? {
        findFrontTask(component, user)?.let { taskId ->
            startMainActivity(context, component, user)
            return taskId
        }

        val activityTaskManager = ActivityTaskManager.getService()
        var listener: TaskStackListener? = null
        try {
            return withTimeoutOrNull(TASK_ID_TIMEOUT_MS.milliseconds) {
                suspendCancellableCoroutine { continuation ->
                    val resumed = AtomicBoolean(false)
                    fun onTaskFound(taskId: Int) {
                        if (resumed.compareAndSet(false, true)) continuation.resume(taskId)
                    }
                    listener = object : TaskStackListener() {
                        override fun onTaskCreated(taskId: Int, componentName: ComponentName?) {
                            if (componentName?.packageName == component.packageName) {
                                onTaskFound(taskId)
                            }
                        }

                        override fun onTaskMovedToFront(taskInfo: ActivityManager.RunningTaskInfo) {
                            if (taskInfo.baseActivity?.packageName == component.packageName) {
                                onTaskFound(taskInfo.taskId)
                            }
                        }
                    }
                    activityTaskManager.registerTaskStackListener(listener)
                    startMainActivity(context, component, user)
                }
            }
        } finally {
            listener?.let { activityTaskManager.unregisterTaskStackListener(it) }
        }
    }

    private suspend fun awaitLockTaskModeState(state: Int): Boolean {
        val activityTaskManager = ActivityTaskManager.getService()
        return withTimeoutOrNull(LOCK_TASK_TIMEOUT_MS.milliseconds) {
            while (activityTaskManager.lockTaskModeState != state) {
                delay(LOCK_TASK_POLL_INTERVAL_MS)
            }
        } != null
    }

    private fun findFrontTask(component: ComponentName, user: UserHandle): Int? =
        ActivityTaskManager.getInstance().getTasks(1).firstOrNull()
            ?.takeIf { it.baseActivity?.packageName == component.packageName && it.userId == user.identifier }
            ?.taskId

    private suspend fun dismissKeyguardAsync(context: Context): Boolean {
        if (!context.keyguardManager().isKeyguardLocked) {
            return true
        }
        wakeUpIfNeeded()

        return withTimeoutOrNull(UNLOCK_TIMEOUT_MS.milliseconds) {
            suspendCancellableCoroutine { continuation ->
                val resumed = AtomicBoolean(false)
                fun onResult(unlocked: Boolean) {
                    Log.d(Constants.LOG_TAG, "Keyguard dismissed: $unlocked")
                    if (resumed.compareAndSet(false, true)) continuation.resume(unlocked)
                }
                val callback = object : IKeyguardDismissCallback.Stub() {
                    override fun onDismissSucceeded() = onResult(true)
                    override fun onDismissCancelled() = onResult(false)
                    override fun onDismissError() = onResult(false)
                }
                try {
                    WindowManagerGlobal.getWindowManagerService()!!.dismissKeyguard(callback, null)
                } catch (e: Exception) {
                    Log.e(Constants.LOG_TAG, "Error dismissing keyguard", e)
                    onResult(false)
                }
            }
        } ?: false
    }

    private fun wakeUpIfNeeded() {
        val powerManager = IPowerManager.Stub.asInterface(
            ServiceManager.getService(Context.POWER_SERVICE)
        )
        if (!powerManager.isInteractive) {
            powerManager.wakeUp(
                SystemClock.uptimeMillis(),
                WAKE_REASON_APPLICATION,
                Constants.LOG_TAG,
                null,
            )
        }
    }
}
