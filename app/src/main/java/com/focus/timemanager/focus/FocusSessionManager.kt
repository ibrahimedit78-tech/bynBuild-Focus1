package com.focus.timemanager.focus

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import com.focus.timemanager.data.FocusRepository
import com.focus.timemanager.data.FocusSessionState
import com.focus.timemanager.data.FocusTask
import com.focus.timemanager.data.StrictnessLevel
import com.focus.timemanager.data.TaskStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object FocusSessionManager {
    private lateinit var appContext: Context
    private lateinit var repository: FocusRepository

    private val _state = MutableStateFlow(FocusSessionState())
    val state: StateFlow<FocusSessionState> = _state.asStateFlow()

    fun init(context: Context, repo: FocusRepository) {
        appContext = context.applicationContext
        repository = repo
    }

    fun startTask(task: FocusTask) {
        val totalSec = (task.durationMinutes.coerceAtLeast(1)) * 60
        repository.setTaskStatus(task.id, TaskStatus.IN_PROGRESS)
        _state.value = FocusSessionState(
            isRunning = true,
            isOnBreak = false,
            isTimeUp = false,
            breakFinished = false,
            activeTaskId = task.id,
            activeTaskTitle = task.title,
            assignedPackages = task.assignedPackages,
            taskUrl = task.taskUrl,
            strictnessLevel = task.strictnessLevel,
            remainingSeconds = totalSec,
            totalSeconds = totalSec
        )
        startForegroundMonitor()
    }

    fun startBreak(breakMinutes: Int) {
        val current = _state.value
        val sec = (breakMinutes.coerceAtLeast(1)) * 60
        _state.value = current.copy(
            isOnBreak = true,
            breakFinished = false,
            breakRemainingSeconds = sec,
            breakTotalSeconds = sec
        )
        startForegroundMonitor()
    }

    fun endBreakAndReturnToTask() {
        val current = _state.value
        if (current.activeTaskId != null && current.remainingSeconds > 0) {
            _state.value = current.copy(
                isRunning = true,
                isOnBreak = false,
                breakFinished = false,
                breakRemainingSeconds = 0
            )
            startForegroundMonitor()
        } else {
            _state.value = current.copy(
                isOnBreak = false,
                breakFinished = false,
                breakRemainingSeconds = 0
            )
            stopForegroundMonitor()
        }
    }

    fun stopStrictnessConfirmed() {
        val current = _state.value
        current.activeTaskId?.let { id ->
            val task = repository.data.value.tasks.find { it.id == id }
            if (task != null && task.status == TaskStatus.IN_PROGRESS) {
                repository.setTaskStatus(id, TaskStatus.PENDING)
            }
        }
        _state.value = FocusSessionState()
        stopForegroundMonitor()
    }

    fun completeActiveTask() {
        val current = _state.value
        current.activeTaskId?.let { id ->
            repository.setTaskStatus(id, TaskStatus.COMPLETED)
        }
        _state.value = FocusSessionState()
        stopForegroundMonitor()
    }

    fun extendActiveTask(extraMinutes: Int) {
        val current = _state.value
        val extraSec = (extraMinutes.coerceAtLeast(1)) * 60
        _state.value = current.copy(
            isRunning = true,
            isOnBreak = false,
            isTimeUp = false,
            remainingSeconds = extraSec,
            totalSeconds = extraSec
        )
        startForegroundMonitor()
    }

    fun rescheduleActiveTask(newStartTime: String) {
        val current = _state.value
        val id = current.activeTaskId
        if (id != null) {
            val task = repository.data.value.tasks.find { it.id == id }
            if (task != null) {
                repository.updateTask(
                    task.copy(
                        startTime = newStartTime,
                        status = TaskStatus.RESCHEDULED
                    )
                )
            }
        }
        _state.value = FocusSessionState()
        stopForegroundMonitor()
    }

    internal fun onTickSecond() {
        val current = _state.value
        if (current.isOnBreak) {
            if (current.breakRemainingSeconds > 1) {
                _state.value = current.copy(breakRemainingSeconds = current.breakRemainingSeconds - 1)
            } else if (!current.breakFinished) {
                // Break ended: do NOT auto-start strictness; wait for user!
                _state.value = current.copy(
                    isRunning = false,
                    isOnBreak = false,
                    breakFinished = true,
                    breakRemainingSeconds = 0
                )
            }
            return
        }

        if (current.isRunning && !current.isTimeUp) {
            if (current.remainingSeconds > 1) {
                _state.value = current.copy(remainingSeconds = current.remainingSeconds - 1)
            } else {
                // Time up: stop blocking and wait for user decision (Complete / Extend / Reschedule)
                _state.value = current.copy(
                    isRunning = false,
                    isTimeUp = true,
                    remainingSeconds = 0
                )
            }
        }
    }

    fun isPackageAllowedNow(packageName: String): Boolean {
        val current = _state.value
        if (!current.isRunning || current.isOnBreak || current.isTimeUp) return true
        if (packageName.isBlank()) return true

        val safeSystem = PermissionHelper.getAlwaysSafeSystemPackages(appContext)
        if (packageName in safeSystem) return true

        // Allow launcher in Levels 1 & 2 so user can navigate home safely
        val launcher = PermissionHelper.getDefaultLauncherPackage(appContext)
        if (packageName == launcher && current.strictnessLevel != StrictnessLevel.LEVEL_3_MAX) {
            return true
        }

        // Essential always-allowed apps chosen by user
        val essential = repository.data.value.settings.essentialAllowedPackages
        if (packageName in essential) return true

        // Dedicated apps for the active task
        if (packageName in current.assignedPackages) return true

        return false
    }

    fun launchAssignedTaskAppOrUrl(context: Context): Boolean {
        val current = _state.value
        if (current.taskUrl.isNotBlank()) {
            val openedUrl = runCatching {
                val uri = Uri.parse(current.taskUrl.trim())
                val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                true
            }.getOrDefault(false)
            if (openedUrl) return true
        }
        val firstPkg = current.assignedPackages.firstOrNull() ?: return false
        return runCatching {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(firstPkg)
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launchIntent)
                true
            } else {
                false
            }
        }.getOrDefault(false)
    }

    private fun startForegroundMonitor() {
        val intent = Intent(appContext, FocusForegroundService::class.java)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                appContext.startForegroundService(intent)
            } else {
                appContext.startService(intent)
            }
        }
    }

    private fun stopForegroundMonitor() {
        val intent = Intent(appContext, FocusForegroundService::class.java)
        runCatching { appContext.stopService(intent) }
    }
}
