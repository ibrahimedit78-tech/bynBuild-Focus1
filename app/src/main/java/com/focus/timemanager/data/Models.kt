package com.focus.timemanager.data

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class StrictnessLevel(val levelNumber: Int, val titleAr: String, val descriptionAr: String) {
    LEVEL_1_ALERT(
        1,
        "المستوى الأول — تنبيه",
        "تنبيه لطيف عند محاولة فتح تطبيق غير مسموح دون إغلاقه."
    ),
    LEVEL_2_BLOCK(
        2,
        "المستوى الثاني — منع مع تحذير",
        "منع التطبيقات غير المسموحة وعرض شاشة العودة إلى المهمة."
    ),
    LEVEL_3_MAX(
        3,
        "المستوى الثالث — أقصى تركيز",
        "أقوى وضع تركيز مسموح في أندرويد: إرجاع فوري من التطبيقات غير المسموحة مع تقييد اختياري للأقسام المشتتة داخل التطبيقات المدعومة."
    )
}

@Serializable
enum class TaskStatus(val titleAr: String) {
    PENDING("قيد الانتظار"),
    IN_PROGRESS("قيد التنفيذ"),
    COMPLETED("مكتملة"),
    RESCHEDULED("منقولة")
}

@Serializable
data class FocusTask(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val description: String = "",
    val durationMinutes: Int = 30,
    val startTime: String = "09:00",
    val assignedPackages: List<String> = emptyList(),
    val taskUrl: String = "",
    val strictnessLevel: StrictnessLevel = StrictnessLevel.LEVEL_2_BLOCK,
    val status: TaskStatus = TaskStatus.PENDING,
    val dateIso: String = "",
    val fromRoutine: Boolean = false
)

@Serializable
data class RoutineItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val description: String = "",
    val defaultDurationMinutes: Int = 30,
    val preferredStartTime: String = "16:00",
    val assignedPackages: List<String> = emptyList(),
    val taskUrl: String = "",
    val strictnessLevel: StrictnessLevel = StrictnessLevel.LEVEL_2_BLOCK,
    val isEnabled: Boolean = true
)

@Serializable
data class CommitmentBlock(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val startTime: String,
    val endTime: String,
    val isPrayer: Boolean = false,
    val isEnabled: Boolean = true
)

@Serializable
data class UserSettings(
    val userName: String = "",
    val onboardingCompleted: Boolean = false,
    val defaultStrictness: StrictnessLevel = StrictnessLevel.LEVEL_2_BLOCK,
    val essentialAllowedPackages: List<String> = emptyList(),
    val memoryEnabled: Boolean = true,
    val voiceAutoSpeak: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val colorThemeIndex: Int = 0,
    val aiApiBaseUrl: String = "",
    val aiModel: String = "gpt-4o-mini",
    val aiExternalConsent: Boolean = false,
    val restrictDistractingSections: Boolean = true,
    val lastRoutinePromptDate: String = ""
)

@Serializable
enum class ProposalStatus {
    PENDING,
    APPROVED,
    REJECTED
}

@Serializable
data class AiProposal(
    val id: String = UUID.randomUUID().toString(),
    val summary: String,
    val tasksToAdd: List<FocusTask> = emptyList(),
    val tasksToUpdate: List<FocusTask> = emptyList(),
    val taskIdsToComplete: List<String> = emptyList(),
    val needsDurationReview: Boolean = false,
    val status: ProposalStatus = ProposalStatus.PENDING
)

@Serializable
data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val timestampMillis: Long = System.currentTimeMillis(),
    val proposal: AiProposal? = null
)

@Serializable
data class FocusAppData(
    val settings: UserSettings = UserSettings(),
    val tasks: List<FocusTask> = emptyList(),
    val routines: List<RoutineItem> = emptyList(),
    val commitments: List<CommitmentBlock> = emptyList(),
    val chatMessages: List<ChatMessage> = emptyList()
)

data class InstalledAppInfo(
    val packageName: String,
    val label: String
)

data class FocusSessionState(
    val isRunning: Boolean = false,
    val isOnBreak: Boolean = false,
    val isTimeUp: Boolean = false,
    val breakFinished: Boolean = false,
    val activeTaskId: String? = null,
    val activeTaskTitle: String = "",
    val assignedPackages: List<String> = emptyList(),
    val taskUrl: String = "",
    val strictnessLevel: StrictnessLevel = StrictnessLevel.LEVEL_2_BLOCK,
    val remainingSeconds: Int = 0,
    val totalSeconds: Int = 0,
    val breakRemainingSeconds: Int = 0,
    val breakTotalSeconds: Int = 0
)
