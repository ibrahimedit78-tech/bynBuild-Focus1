package com.focus.timemanager.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.focus.timemanager.FocusApp
import com.focus.timemanager.ai.AiAssistantEngine
import com.focus.timemanager.ai.VoiceManager
import com.focus.timemanager.data.ChatMessage
import com.focus.timemanager.data.CommitmentBlock
import com.focus.timemanager.data.FocusAppData
import com.focus.timemanager.data.FocusSessionState
import com.focus.timemanager.data.FocusTask
import com.focus.timemanager.data.InstalledAppInfo
import com.focus.timemanager.data.ProposalStatus
import com.focus.timemanager.data.RoutineItem
import com.focus.timemanager.data.StrictnessLevel
import com.focus.timemanager.data.TaskStatus
import com.focus.timemanager.data.UserSettings
import com.focus.timemanager.focus.FocusSessionManager
import com.focus.timemanager.focus.PermissionHelper
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class FocusViewModel(application: Application) : AndroidViewModel(application) {

    val repository = FocusApp.instance.repository
    val aiEngine = AiAssistantEngine(repository)
    val voiceManager = VoiceManager(application.applicationContext)

    val appData: StateFlow<FocusAppData> = repository.data
    val focusSession: StateFlow<FocusSessionState> = FocusSessionManager.state

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _isAiThinking = MutableStateFlow(false)
    val isAiThinking: StateFlow<Boolean> = _isAiThinking.asStateFlow()

    init {
        refreshInstalledApps()
    }

    private val safeHandler = CoroutineExceptionHandler { _, _ -> }

    fun refreshInstalledApps() {
        viewModelScope.launch(Dispatchers.IO + safeHandler) {
            _installedApps.value = PermissionHelper.getInstalledLaunchableApps(getApplication())
        }
    }

    fun getAppLabel(packageName: String): String {
        return _installedApps.value.firstOrNull { it.packageName == packageName }?.label
            ?: PermissionHelper.getAppLabel(getApplication(), packageName)
    }

    fun sendAiMessage(text: String) {
        val clean = text.trim()
        if (clean.isBlank()) return
        repository.addChatMessage(ChatMessage(isUser = true, text = clean))
        _isAiThinking.value = true
        viewModelScope.launch {
            val reply = aiEngine.processUserMessage(clean)
            repository.addChatMessage(reply)
            _isAiThinking.value = false
            if (repository.data.value.settings.voiceAutoSpeak) {
                voiceManager.speak(reply.text)
            }
        }
    }

    fun approveProposal(messageId: String, editedTasks: List<FocusTask>? = null) {
        repository.applyApprovedProposal(messageId, editedTasks)
    }

    fun rejectProposal(messageId: String) {
        repository.updateProposalStatus(messageId, ProposalStatus.REJECTED)
    }

    fun completeOnboarding(name: String, strictness: StrictnessLevel, selectedRoutineIds: Set<String>) {
        val currentRoutines = repository.data.value.routines
        currentRoutines.forEach { r ->
            repository.updateRoutine(r.copy(isEnabled = r.id in selectedRoutineIds))
        }
        repository.updateSettings {
            it.copy(
                userName = name.trim(),
                defaultStrictness = strictness,
                onboardingCompleted = true
            )
        }
    }

    fun updateSettings(transform: (UserSettings) -> UserSettings) = repository.updateSettings(transform)
    fun saveTask(task: FocusTask) {
        val exists = repository.data.value.tasks.any { it.id == task.id }
        if (exists) repository.updateTask(task) else repository.addTask(task)
    }
    fun deleteTask(id: String) = repository.deleteTask(id)
    fun setTaskStatus(id: String, status: TaskStatus) = repository.setTaskStatus(id, status)

    fun saveRoutine(item: RoutineItem) {
        val exists = repository.data.value.routines.any { it.id == item.id }
        if (exists) repository.updateRoutine(item) else repository.addRoutine(item)
    }
    fun deleteRoutine(id: String) = repository.deleteRoutine(id)
    fun clearRoutineMemory() = repository.clearRoutineMemory()

    fun saveCommitment(block: CommitmentBlock) {
        val exists = repository.data.value.commitments.any { it.id == block.id }
        if (exists) repository.updateCommitment(block) else repository.addCommitment(block)
    }
    fun deleteCommitment(id: String) = repository.deleteCommitment(id)

    fun startTaskFocus(task: FocusTask) = FocusSessionManager.startTask(task)
    fun startBreak(minutes: Int) = FocusSessionManager.startBreak(minutes)
    fun endBreakAndReturn() = FocusSessionManager.endBreakAndReturnToTask()
    fun stopStrictnessConfirmed() = FocusSessionManager.stopStrictnessConfirmed()
    fun completeActiveTask() = FocusSessionManager.completeActiveTask()
    fun extendActiveTask(minutes: Int) = FocusSessionManager.extendActiveTask(minutes)
    fun rescheduleActiveTask(newStartTime: String) = FocusSessionManager.rescheduleActiveTask(newStartTime)

    override fun onCleared() {
        voiceManager.release()
        super.onCleared()
    }
}
