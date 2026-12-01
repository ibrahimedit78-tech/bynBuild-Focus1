package com.focus.timemanager.ai

import com.focus.timemanager.data.AiProposal
import com.focus.timemanager.data.ChatMessage
import com.focus.timemanager.data.FocusRepository
import com.focus.timemanager.data.FocusTask
import com.focus.timemanager.data.StrictnessLevel
import com.focus.timemanager.data.TaskStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class AiAssistantEngine(private val repository: FocusRepository) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    suspend fun processUserMessage(userText: String): ChatMessage = withContext(Dispatchers.IO) {
        val trimmed = userText.trim()
        val settings = repository.data.value.settings
        val apiKey = repository.secureKeyStore.getApiKey()

        // First run our reliable local Arabic NLU so structured proposals ALWAYS work offline too
        val localResult = analyzeLocally(trimmed)

        // If user explicitly consented AND configured an external API endpoint + key, enhance conversational reply
        if (settings.aiExternalConsent && settings.aiApiBaseUrl.isNotBlank() && apiKey.isNotBlank()) {
            val remoteReply = callExternalApi(
                baseUrl = settings.aiApiBaseUrl.trim(),
                model = settings.aiModel.ifBlank { "gpt-4o-mini" },
                apiKey = apiKey,
                userPrompt = trimmed
            )
            if (!remoteReply.isNullOrBlank()) {
                return@withContext ChatMessage(
                    isUser = false,
                    text = remoteReply,
                    proposal = localResult.proposal
                )
            }
        }

        localResult
    }

    private fun callExternalApi(
        baseUrl: String,
        model: String,
        apiKey: String,
        userPrompt: String
    ): String? {
        return runCatching {
            val endpoint = if (baseUrl.endsWith("/chat/completions")) {
                baseUrl
            } else {
                baseUrl.trimEnd('/') + "/chat/completions"
            }

            val todayTasks = repository.getTodayTasks().joinToString("، ") {
                "${it.title} (${it.durationMinutes} د الساعة ${it.startTime})"
            }
            val systemPrompt = buildString {
                append("أنت مساعد ذكي لتطبيق إدارة الوقت FOCUS باللغة العربية. ")
                append("لا تفرض مدة مهمة على المستخدم؛ اطلب منه تأكيد المدة دائماً، ولا تغير الجدول إلا بموافقته. ")
                append("كن مختصراً، ودوداً، وداعماً بلا تأنيب. ")
                if (todayTasks.isNotBlank()) append("مهام اليوم الحالية: $todayTasks.")
            }

            val payload = JSONObject().apply {
                put("model", model)
                put("messages", JSONArray().apply {
                    put(JSONObject().put("role", "system").put("content", systemPrompt))
                    put(JSONObject().put("role", "user").put("content", userPrompt))
                })
                put("temperature", 0.5)
            }

            val request = Request.Builder()
                .url(endpoint)
                .addHeader("Authorization", "Bearer $apiKey")
                .addHeader("Content-Type", "application/json")
                .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val body = response.body?.string() ?: return@use null
                val json = JSONObject(body)
                json.getJSONArray("choices")
                    .getJSONObject(0)
                    .getJSONObject("message")
                    .getString("content")
                    .trim()
            }
        }.getOrNull()
    }

    private fun analyzeLocally(input: String): ChatMessage {
        val normalized = normalizeArabicDigits(input)
        val todayTasks = repository.getTodayTasks()
        val pendingTasks = todayTasks.filter {
            it.status == TaskStatus.PENDING || it.status == TaskStatus.IN_PROGRESS
        }
        val defaultStrictness = repository.data.value.settings.defaultStrictness

        // 1. User feels tired -> lighten schedule proposal
        if (containsAny(normalized, listOf("تعب", "متعب", "مرهق", "خفف جدول", "تخفيف"))) {
            if (pendingTasks.isEmpty()) {
                return ChatMessage(
                    isUser = false,
                    text = "سلامتك! جدولك اليوم خفيف بالفعل ولا توجد مهام متبقية. خذ قسطاً مريحاً من الراحة."
                )
            }
            val updated = pendingTasks.mapIndexed { idx, task ->
                val newStart = repository.suggestNextFreeSlot(task.durationMinutes, task.id)
                val shiftedMin = FocusRepository.timeToMinutes(newStart) + idx * 55
                task.copy(
                    startTime = FocusRepository.minutesToTime(shiftedMin),
                    strictnessLevel = StrictnessLevel.LEVEL_1_ALERT
                )
            }
            return ChatMessage(
                isUser = false,
                text = "أتفهم شعورك بالتعب. أقترح تخفيف ضغط اليوم عبر مباعدة المهام المتبقية وتقليل مستوى الصرامة إلى التنبيه اللطيف (مع إبقاء المدد التي حددتها كما هي). هل توافق على هذا التعديل؟",
                proposal = AiProposal(
                    summary = "تخفيف الجدول ومباعدة المهام (${updated.size} مهام)",
                    tasksToUpdate = updated
                )
            )
        }

        // 2. Exam tomorrow -> add extra study time proposal
        if (containsAny(normalized, listOf("اختبار", "امتحان", "مذاكرة إضافية", "وقت إضافي للمذاكرة"))) {
            val extractedMin = extractMinutes(normalized)
            val duration = extractedMin ?: 45
            val slot = repository.suggestNextFreeSlot(duration)
            val studyTask = FocusTask(
                title = "جلسة مذاكرة للاختبار",
                description = "مراجعة مركزة استعداداً للاختبار",
                durationMinutes = duration,
                startTime = slot,
                strictnessLevel = StrictnessLevel.LEVEL_3_MAX,
                dateIso = repository.todayIso()
            )
            val note = if (extractedMin == null) {
                "اقترحت 45 دقيقة بشكل مبدئي، ويمكنك تعديل المدة التي تناسبك قبل الاعتماد."
            } else {
                "حسب المدة التي طلبتها ($duration دقيقة)."
            }
            return ChatMessage(
                isUser = false,
                text = "بالتوفيق في اختبارك! أقترح إضافة «جلسة مذاكرة للاختبار» الساعة $slot بمراعاة أوقات الصلاة والالتزامات. $note",
                proposal = AiProposal(
                    summary = "إضافة جلسة مذاكرة للاختبار ($duration دقيقة)",
                    tasksToAdd = listOf(studyTask),
                    needsDurationReview = extractedMin == null
                )
            )
        }

        // 3. Finished task & asking for next task
        if (containsAny(normalized, listOf("انتهيت", "خلصت", "أنهيت", "المهمة التالية", "ايش بعد"))) {
            val currentTask = pendingTasks.firstOrNull { task ->
                normalized.contains(task.title.take(5))
            } ?: pendingTasks.firstOrNull()

            if (currentTask == null) {
                return ChatMessage(
                    isUser = false,
                    text = "أحسنت! لا توجد مهام متبقية في جدولك لليوم."
                )
            }
            val nextTask = pendingTasks.firstOrNull { it.id != currentTask.id }
            val nextText = if (nextTask != null) {
                "المهمة التالية المقترحة هي: «${nextTask.title}» (${nextTask.durationMinutes} دقيقة، الساعة ${nextTask.startTime})."
            } else {
                "هذه كانت آخر مهمة متبقية في جدولك اليوم!"
            }
            return ChatMessage(
                isUser = false,
                text = "رائع! هل أعتمد إنهاء مهمة «${currentTask.title}»؟ $nextText",
                proposal = AiProposal(
                    summary = "اعتماد إكمال: ${currentTask.title}",
                    taskIdsToComplete = listOf(currentTask.id)
                )
            )
        }

        // 4. Appointment / Rearrange schedule
        if (containsAny(normalized, listOf("موعد", "أعد ترتيب", "اعادة ترتيب", "رتب يومي", "جدولي مزدحم"))) {
            if (pendingTasks.isEmpty()) {
                return ChatMessage(
                    isUser = false,
                    text = "لا توجد مهام حالية لإعادة ترتيبها. يمكنك إضافة موعدك من شاشة الجدول اليومي وسأراعي وقته تلقائياً."
                )
            }
            val rearranged = repository.scheduleDraftTasks(pendingTasks, startFromNow = true)
            return ChatMessage(
                isUser = false,
                text = "أعدت ترتيب المهام المتبقية بفترات راحة بينها ومراعاة أوقات الصلاة والالتزامات. راجع الأوقات الجديدة واضغط اعتماد إذا ناسبتك:",
                proposal = AiProposal(
                    summary = "إعادة ترتيب ${rearranged.size} مهام متبقية",
                    tasksToUpdate = rearranged
                )
            )
        }

        // 5. Routine request
        if (containsAny(normalized, listOf("روتيني", "المهام المعتادة", "الروتين"))) {
            val enabledRoutines = repository.data.value.routines.filter { it.isEnabled }
            if (enabledRoutines.isEmpty()) {
                return ChatMessage(
                    isUser = false,
                    text = "لا توجد مهام محفوظة في روتينك اليومي حالياً. يمكنك إضافتها من شاشة الروتين اليومي."
                )
            }
            val drafts = repository.scheduleDraftTasks(
                enabledRoutines.map { r ->
                    FocusTask(
                        title = r.title,
                        description = r.description,
                        durationMinutes = r.defaultDurationMinutes,
                        startTime = r.preferredStartTime,
                        assignedPackages = r.assignedPackages,
                        taskUrl = r.taskUrl,
                        strictnessLevel = r.strictnessLevel,
                        dateIso = repository.todayIso(),
                        fromRoutine = true
                    )
                }
            )
            return ChatMessage(
                isUser = false,
                text = "هذه مهام روتينك اليومي المعتادة (${drafts.size} مهام). يمكنك تعديل مدة أي مهمة أو حذفها قبل الاعتماد:",
                proposal = AiProposal(
                    summary = "إضافة مهام الروتين اليومي (${drafts.size} مهام)",
                    tasksToAdd = drafts
                )
            )
        }

        // 6. General task extraction from natural Arabic sentence
        val parsedDrafts = parseTasksFromArabicText(normalized, defaultStrictness)
        if (parsedDrafts.isNotEmpty()) {
            val anyMissingDuration = parsedDrafts.any { it.second }
            val scheduled = repository.scheduleDraftTasks(parsedDrafts.map { it.first })
            val durationNote = if (anyMissingDuration) {
                "لاحظ أن بعض المهام لم تذكر مدتها؛ حدّث المدة التي تناسبك في البطاقة أدناه قبل الاعتماد."
            } else {
                "رتبتها لك حسب المدد التي حددتها مع مراعاة أوقات الصلاة وفواصل الراحة."
            }
            return ChatMessage(
                isUser = false,
                text = "فهمت مهامك (${scheduled.size} مهام)! $durationNote",
                proposal = AiProposal(
                    summary = "إضافة ${scheduled.size} مهام إلى جدول اليوم",
                    tasksToAdd = scheduled,
                    needsDurationReview = anyMissingDuration
                )
            )
        }

        return ChatMessage(
            isUser = false,
            text = "يمكنني مساعدتك في تنظيم يومك! جرّب أن تكتب مثلاً:\n" +
                "«اليوم عندي واجبات رياضيات 40 دقيقة، وحفظ قرآن 30 دقيقة، وقراءة قصة إنجليزية 25 دقيقة»\n" +
                "أو قل: «اليوم أشعر بالتعب، خفف جدولي»."
        )
    }

    /**
     * Parses natural Arabic list of tasks.
     * Returns List of Pair(FocusTask, missingExplicitDuration).
     */
    fun parseTasksFromArabicText(
        rawText: String,
        defaultStrictness: StrictnessLevel
    ): List<Pair<FocusTask, Boolean>> {
        val text = normalizeArabicDigits(rawText)
            .replace("اليوم عندي", "")
            .replace("عندي اليوم", "")
            .replace("أريد أنجز", "")
            .replace("أبغى", "")
            .replace("اريد", "")
            .replace("عندي", "")
            .trim()

        val rawSegments = text.split(Regex("[،,\\n]+|\\s+و(?=\\S{3,})"))
            .map { it.trim() }
            .filter { it.length >= 2 }

        val results = mutableListOf<Pair<FocusTask, Boolean>>()
        val routines = repository.data.value.routines

        for (seg in rawSegments) {
            val explicitMin = extractMinutes(seg)
            val cleanTitle = seg
                .replace(Regex("\\d+\\s*(دقيقة|دقائق|دقيقه|ساعة|ساعات|ساعه|د)"), "")
                .replace(Regex("(لمدة|مدة|نصف ساعة|ساعة ونصف|ربع ساعة)"), "")
                .replace(Regex("^و\\s*"), "")
                .trim(' ', '.', '،', '-')

            if (cleanTitle.length < 2) continue

            // Check if matches remembered routine for duration/app suggestions
            val matchedRoutine = routines.firstOrNull {
                cleanTitle.contains(it.title, ignoreCase = true) ||
                    it.title.contains(cleanTitle, ignoreCase = true)
            }

            val finalDuration = explicitMin ?: matchedRoutine?.defaultDurationMinutes ?: 30
            val missingDuration = explicitMin == null

            results.add(
                FocusTask(
                    title = cleanTitle,
                    description = matchedRoutine?.description.orEmpty(),
                    durationMinutes = finalDuration,
                    assignedPackages = matchedRoutine?.assignedPackages.orEmpty(),
                    taskUrl = matchedRoutine?.taskUrl.orEmpty(),
                    strictnessLevel = matchedRoutine?.strictnessLevel ?: defaultStrictness,
                    dateIso = repository.todayIso(),
                    fromRoutine = matchedRoutine != null
                ) to missingDuration
            )
        }
        return results
    }

    private fun extractMinutes(text: String): Int? {
        if (text.contains("ساعة ونصف") || text.contains("ساعه ونصف")) return 90
        if (text.contains("نصف ساعة") || text.contains("نص ساعة") || text.contains("نصف ساعه")) return 30
        if (text.contains("ربع ساعة") || text.contains("ربع ساعه")) return 15

        val hourMatch = Regex("(\\d+)\\s*(ساعة|ساعات|ساعه)").find(text)
        if (hourMatch != null) {
            val hours = hourMatch.groupValues[1].toIntOrNull() ?: 1
            return (hours * 60).coerceIn(5, 360)
        }
        val minMatch = Regex("(\\d+)\\s*(دقيقة|دقائق|دقيقه|د)").find(text)
        if (minMatch != null) {
            return minMatch.groupValues[1].toIntOrNull()?.coerceIn(5, 360)
        }
        return null
    }

    private fun normalizeArabicDigits(input: String): String {
        val arabic = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
        var out = input
        arabic.forEachIndexed { idx, c -> out = out.replace(c, ('0' + idx)) }
        return out
    }

    private fun containsAny(text: String, keywords: List<String>): Boolean {
        return keywords.any { text.contains(it, ignoreCase = true) }
    }
}
