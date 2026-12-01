package com.focus.timemanager.data

import android.content.Context
import com.focus.timemanager.focus.PermissionHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class FocusRepository(private val context: Context) {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    val secureKeyStore = SecureKeyStore(context)
    private val dataFile = File(context.filesDir, "focus_data_v1.json")

    private val _data = MutableStateFlow(loadInitialData())
    val data: StateFlow<FocusAppData> = _data.asStateFlow()

    private fun loadInitialData(): FocusAppData {
        if (dataFile.exists()) {
            val loaded = runCatching {
                json.decodeFromString<FocusAppData>(dataFile.readText(Charsets.UTF_8))
            }.getOrNull()
            if (loaded != null) return loaded
        }

        val defaultEssential = runCatching { PermissionHelper.detectDefaultEssentialPackages(context) }.getOrDefault(emptyList())
        val initial = FocusAppData(
            settings = UserSettings(
                essentialAllowedPackages = defaultEssential
            ),
            routines = defaultRoutines(),
            commitments = defaultCommitments(),
            chatMessages = listOf(
                ChatMessage(
                    isUser = false,
                    text = "أهلاً بك في FOCUS! أخبرني بالمهام التي تريد إنجازها اليوم مع المدة التي تفضلها لكل مهمة، وسأرتب لك جدولاً متوازناً يراعي أوقات صلاتك وراحتك."
                )
            )
        )
        saveToDisk(initial)
        return initial
    }

    private fun saveToDisk(newData: FocusAppData) {
        runCatching {
            dataFile.writeText(json.encodeToString(newData), Charsets.UTF_8)
        }
    }

    private fun persist(newData: FocusAppData) {
        _data.value = newData
        saveToDisk(newData)
    }

    fun todayIso(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }

    fun todayArabicDisplay(): String {
        val locale = Locale("ar")
        return SimpleDateFormat("EEEE، d MMMM yyyy", locale).format(Date())
    }

    fun updateSettings(transform: (UserSettings) -> UserSettings) {
        val current = _data.value
        persist(current.copy(settings = transform(current.settings)))
    }

    fun getTodayTasks(): List<FocusTask> {
        val today = todayIso()
        return _data.value.tasks
            .filter { it.dateIso.isBlank() || it.dateIso == today }
            .sortedBy { timeToMinutes(it.startTime) }
    }

    fun addTask(task: FocusTask) {
        val today = todayIso()
        val finalTask = if (task.dateIso.isBlank()) task.copy(dateIso = today) else task
        val current = _data.value
        persist(current.copy(tasks = current.tasks + finalTask))
    }

    fun addTasks(tasks: List<FocusTask>) {
        if (tasks.isEmpty()) return
        val today = todayIso()
        val normalized = tasks.map { if (it.dateIso.isBlank()) it.copy(dateIso = today) else it }
        val current = _data.value
        persist(current.copy(tasks = current.tasks + normalized))
    }

    fun updateTask(updated: FocusTask) {
        val current = _data.value
        val newList = current.tasks.map { if (it.id == updated.id) updated else it }
        persist(current.copy(tasks = newList))
    }

    fun deleteTask(taskId: String) {
        val current = _data.value
        persist(current.copy(tasks = current.tasks.filterNot { it.id == taskId }))
    }

    fun setTaskStatus(taskId: String, status: TaskStatus) {
        val current = _data.value
        val newList = current.tasks.map {
            if (it.id == taskId) it.copy(status = status) else it
        }
        persist(current.copy(tasks = newList))
    }

    fun addRoutine(item: RoutineItem) {
        val current = _data.value
        persist(current.copy(routines = current.routines + item))
    }

    fun updateRoutine(item: RoutineItem) {
        val current = _data.value
        persist(current.copy(routines = current.routines.map { if (it.id == item.id) item else it }))
    }

    fun deleteRoutine(id: String) {
        val current = _data.value
        persist(current.copy(routines = current.routines.filterNot { it.id == id }))
    }

    fun clearRoutineMemory() {
        val current = _data.value
        persist(current.copy(routines = emptyList()))
    }

    fun addCommitment(block: CommitmentBlock) {
        val current = _data.value
        persist(current.copy(commitments = current.commitments + block))
    }

    fun updateCommitment(block: CommitmentBlock) {
        val current = _data.value
        persist(current.copy(commitments = current.commitments.map { if (it.id == block.id) block else it }))
    }

    fun deleteCommitment(id: String) {
        val current = _data.value
        persist(current.copy(commitments = current.commitments.filterNot { it.id == id }))
    }

    fun addChatMessage(message: ChatMessage) {
        val current = _data.value
        persist(current.copy(chatMessages = current.chatMessages + message))
    }

    fun updateProposalStatus(messageId: String, status: ProposalStatus) {
        val current = _data.value
        val updatedMessages = current.chatMessages.map { msg ->
            if (msg.id == messageId && msg.proposal != null) {
                msg.copy(proposal = msg.proposal.copy(status = status))
            } else {
                msg
            }
        }
        persist(current.copy(chatMessages = updatedMessages))
    }

    fun applyApprovedProposal(messageId: String, editedTasksToAdd: List<FocusTask>? = null) {
        val current = _data.value
        val message = current.chatMessages.find { it.id == messageId } ?: return
        val proposal = message.proposal ?: return
        if (proposal.status == ProposalStatus.APPROVED) return

        val today = todayIso()
        var tasks = current.tasks.toMutableList()

        // Complete requested tasks
        if (proposal.taskIdsToComplete.isNotEmpty()) {
            tasks = tasks.map { t ->
                if (t.id in proposal.taskIdsToComplete) t.copy(status = TaskStatus.COMPLETED) else t
            }.toMutableList()
        }

        // Update existing tasks
        for (upd in proposal.tasksToUpdate) {
            val idx = tasks.indexOfFirst { it.id == upd.id }
            if (idx >= 0) tasks[idx] = upd
        }

        // Add new tasks
        val toAdd = (editedTasksToAdd ?: proposal.tasksToAdd).map {
            if (it.dateIso.isBlank()) it.copy(dateIso = today) else it
        }
        tasks.addAll(toAdd)

        val updatedMessages = current.chatMessages.map { msg ->
            if (msg.id == messageId && msg.proposal != null) {
                msg.copy(proposal = msg.proposal.copy(status = ProposalStatus.APPROVED))
            } else {
                msg
            }
        }

        persist(current.copy(tasks = tasks, chatMessages = updatedMessages))
    }

    fun importRoutinesForToday(selectedRoutineIds: Set<String>) {
        val today = todayIso()
        val existingTitles = getTodayTasks().map { it.title.trim() }.toSet()
        val routinesToImport = _data.value.routines.filter {
            it.id in selectedRoutineIds && it.title.trim() !in existingTitles
        }
        val scheduled = scheduleDraftTasks(
            routinesToImport.map { r ->
                FocusTask(
                    title = r.title,
                    description = r.description,
                    durationMinutes = r.defaultDurationMinutes,
                    startTime = r.preferredStartTime,
                    assignedPackages = r.assignedPackages,
                    taskUrl = r.taskUrl,
                    strictnessLevel = r.strictnessLevel,
                    dateIso = today,
                    fromRoutine = true
                )
            }
        )
        addTasks(scheduled)
        updateSettings { it.copy(lastRoutinePromptDate = today) }
    }

    fun dismissRoutinePromptForToday() {
        updateSettings { it.copy(lastRoutinePromptDate = todayIso()) }
    }

    fun clearAllUserData() {
        secureKeyStore.clearAll()
        val defaultEssential = runCatching { PermissionHelper.detectDefaultEssentialPackages(context) }.getOrDefault(emptyList())
        persist(
            FocusAppData(
                settings = UserSettings(essentialAllowedPackages = defaultEssential),
                routines = defaultRoutines(),
                commitments = defaultCommitments(),
                chatMessages = listOf(
                    ChatMessage(
                        isUser = false,
                        text = "تم مسح جميع البيانات المحلية بنجاح. يمكنك البدء من جديد في أي وقت."
                    )
                )
            )
        )
    }

    /**
     * Suggests non-overlapping start times respecting active prayer/commitment blocks
     * and leaving a comfortable 10-minute breathing gap between tasks.
     */
    fun scheduleDraftTasks(drafts: List<FocusTask>, startFromNow: Boolean = true): List<FocusTask> {
        val busyRanges = mutableListOf<IntRange>()
        // Add commitments & prayers
        for (c in _data.value.commitments.filter { it.isEnabled }) {
            val s = timeToMinutes(c.startTime)
            val e = timeToMinutes(c.endTime).coerceAtLeast(s + 15)
            busyRanges.add(s until e)
        }
        // Add existing pending/in-progress today tasks
        for (t in getTodayTasks().filter { it.status == TaskStatus.PENDING || it.status == TaskStatus.IN_PROGRESS }) {
            val s = timeToMinutes(t.startTime)
            val e = s + t.durationMinutes + 10
            busyRanges.add(s until e)
        }

        val nowCal = Calendar.getInstance()
        val nowMin = nowCal.get(Calendar.HOUR_OF_DAY) * 60 + nowCal.get(Calendar.MINUTE)
        var cursor = if (startFromNow) ((nowMin + 14) / 15) * 15 else 9 * 60
        if (cursor < 6 * 60) cursor = 9 * 60

        val result = mutableListOf<FocusTask>()
        for (draft in drafts) {
            val duration = draft.durationMinutes.coerceAtLeast(5)
            val slotStart = findFreeSlot(cursor, duration, busyRanges)
            val assignedTime = minutesToTime(slotStart)
            busyRanges.add(slotStart until (slotStart + duration + 10))
            cursor = slotStart + duration + 10
            result.add(draft.copy(startTime = assignedTime, dateIso = todayIso()))
        }
        return result
    }

    fun suggestNextFreeSlot(durationMinutes: Int, excludeTaskId: String? = null): String {
        val busyRanges = mutableListOf<IntRange>()
        for (c in _data.value.commitments.filter { it.isEnabled }) {
            val s = timeToMinutes(c.startTime)
            val e = timeToMinutes(c.endTime).coerceAtLeast(s + 15)
            busyRanges.add(s until e)
        }
        for (t in getTodayTasks().filter {
            it.id != excludeTaskId && (it.status == TaskStatus.PENDING || it.status == TaskStatus.IN_PROGRESS)
        }) {
            val s = timeToMinutes(t.startTime)
            val e = s + t.durationMinutes + 10
            busyRanges.add(s until e)
        }

        val nowCal = Calendar.getInstance()
        val nowMin = nowCal.get(Calendar.HOUR_OF_DAY) * 60 + nowCal.get(Calendar.MINUTE) + 15
        val rounded = ((nowMin + 14) / 15) * 15
        val slot = findFreeSlot(rounded, durationMinutes.coerceAtLeast(5), busyRanges)
        return minutesToTime(slot)
    }

    private fun findFreeSlot(startMin: Int, duration: Int, busy: List<IntRange>): Int {
        var candidate = startMin.coerceIn(0, 23 * 60)
        var attempts = 0
        while (attempts < 96) {
            val end = candidate + duration
            val conflict = busy.firstOrNull { range ->
                candidate < range.last + 1 && end > range.first
            }
            if (conflict == null) return candidate
            candidate = conflict.last + 6
            if (candidate >= 23 * 60 + 30) return 9 * 60
            attempts++
        }
        return candidate
    }

    companion object {
        fun timeToMinutes(hhmm: String): Int {
            val parts = hhmm.trim().split(":")
            if (parts.size != 2) return 9 * 60
            val h = parts[0].toIntOrNull()?.coerceIn(0, 23) ?: 9
            val m = parts[1].toIntOrNull()?.coerceIn(0, 59) ?: 0
            return h * 60 + m
        }

        fun minutesToTime(totalMinutes: Int): String {
            val normalized = ((totalMinutes % (24 * 60)) + (24 * 60)) % (24 * 60)
            val h = normalized / 60
            val m = normalized % 60
            return String.format(Locale.US, "%02d:%02d", h, m)
        }

        fun defaultRoutines(): List<RoutineItem> = listOf(
            RoutineItem(
                title = "حفظ القرآن",
                description = "ورد الحفظ اليومي",
                defaultDurationMinutes = 30,
                preferredStartTime = "06:30",
                strictnessLevel = StrictnessLevel.LEVEL_2_BLOCK
            ),
            RoutineItem(
                title = "تسميع القرآن",
                description = "مراجعة وتسميع المحفوظ",
                defaultDurationMinutes = 20,
                preferredStartTime = "07:15",
                strictnessLevel = StrictnessLevel.LEVEL_2_BLOCK
            ),
            RoutineItem(
                title = "قراءة قصة باللغة الإنجليزية",
                description = "تطوير مهارة القراءة والاستماع",
                defaultDurationMinutes = 25,
                preferredStartTime = "17:00",
                strictnessLevel = StrictnessLevel.LEVEL_2_BLOCK
            ),
            RoutineItem(
                title = "الدراسة",
                description = "مراجعة الدروس الأساسية",
                defaultDurationMinutes = 45,
                preferredStartTime = "18:00",
                strictnessLevel = StrictnessLevel.LEVEL_3_MAX
            ),
            RoutineItem(
                title = "الواجبات",
                description = "إنجاز الواجبات اليومية",
                defaultDurationMinutes = 40,
                preferredStartTime = "19:30",
                strictnessLevel = StrictnessLevel.LEVEL_2_BLOCK
            )
        )

        fun defaultCommitments(): List<CommitmentBlock> = listOf(
            CommitmentBlock(title = "صلاة الفجر", startTime = "05:00", endTime = "05:30", isPrayer = true),
            CommitmentBlock(title = "صلاة الظهر", startTime = "12:15", endTime = "12:45", isPrayer = true),
            CommitmentBlock(title = "صلاة العصر", startTime = "15:30", endTime = "16:00", isPrayer = true),
            CommitmentBlock(title = "صلاة المغرب", startTime = "18:00", endTime = "18:25", isPrayer = true),
            CommitmentBlock(title = "صلاة العشاء", startTime = "19:30", endTime = "20:00", isPrayer = true)
        )
    }
}
