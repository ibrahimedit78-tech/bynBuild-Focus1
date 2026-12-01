package com.focus.timemanager.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focus.timemanager.data.CommitmentBlock
import com.focus.timemanager.data.FocusTask
import com.focus.timemanager.data.StrictnessLevel
import com.focus.timemanager.data.TaskStatus
import com.focus.timemanager.ui.FocusViewModel
import com.focus.timemanager.ui.theme.FocusAmber
import com.focus.timemanager.ui.theme.FocusBlue
import com.focus.timemanager.ui.theme.FocusDanger
import com.focus.timemanager.ui.theme.FocusGreen
import com.focus.timemanager.ui.theme.FocusNavyBg
import com.focus.timemanager.ui.theme.FocusNavyBorder
import com.focus.timemanager.ui.theme.FocusNavyCard
import com.focus.timemanager.ui.theme.FocusTextLight
import com.focus.timemanager.ui.theme.FocusTextMuted

@Composable
fun ScheduleScreen(
    viewModel: FocusViewModel,
    onOpenTaskDetail: (String) -> Unit,
    onOpenNewTask: () -> Unit,
    onOpenChatAdd: () -> Unit,
    onStartFocus: (FocusTask) -> Unit
) {
    val data by viewModel.appData.collectAsState()
    val todayTasks = viewModel.repository.getTodayTasks()
    var showAddCommitment by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("الجدول اليومي", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = FocusTextLight)
                Text(viewModel.repository.todayArabicDisplay(), fontSize = 12.sp, color = FocusTextMuted)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onOpenChatAdd, shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = FocusBlue, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("بالمحادثة", color = FocusTextLight, fontSize = 12.sp)
                }
                Button(
                    onClick = onOpenNewTask,
                    colors = ButtonDefaults.buttonColors(containerColor = FocusGreen),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Text("مهمة", color = Color.White, fontSize = 12.sp)
                }
            }
        }

        // Commitments & Prayer Times Strip
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(FocusNavyCard)
                .border(1.dp, FocusNavyBorder, RoundedCornerShape(16.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("أوقات الصلاة والالتزامات المحجوزة", color = FocusAmber, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                TextButton(onClick = { showAddCommitment = true }) {
                    Text("+ موعد", color = FocusGreen, fontSize = 12.sp)
                }
            }
            data.commitments.filter { it.isEnabled }.forEach { block ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${block.title} (${block.startTime} - ${block.endTime})",
                        color = FocusTextMuted,
                        fontSize = 12.sp
                    )
                    if (!block.isPrayer) {
                        IconButton(
                            onClick = { viewModel.deleteCommitment(block.id) },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(Icons.Rounded.Delete, contentDescription = "حذف", tint = FocusTextMuted, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        // Tasks List
        if (todayTasks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(FocusNavyCard)
                    .padding(28.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "لا توجد مهام مجدولة لليوم. أضف مهمة يدوياً أو عبر المحادثة مع المساعد.",
                    color = FocusTextMuted,
                    fontSize = 14.sp
                )
            }
        } else {
            todayTasks.forEach { task ->
                val done = task.status == TaskStatus.COMPLETED
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(FocusNavyCard)
                        .border(1.dp, if (done) FocusGreen.copy(alpha = 0.4f) else FocusNavyBorder, RoundedCornerShape(16.dp))
                        .clickable { onOpenTaskDetail(task.id) }
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                if (done) Icons.Rounded.CheckCircle else Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = if (done) FocusGreen else FocusBlue,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(task.title, color = FocusTextLight, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text(
                                    "${task.startTime} • ${task.durationMinutes} دقيقة • ${task.status.titleAr}",
                                    color = FocusTextMuted,
                                    fontSize = 12.sp
                                )
                            }
                        }
                        if (!done) {
                            Button(
                                onClick = { onStartFocus(task) },
                                colors = ButtonDefaults.buttonColors(containerColor = FocusGreen),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Text("ابدأ", color = Color.White, fontSize = 12.sp)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(task.strictnessLevel.titleAr, color = FocusBlue, fontSize = 11.sp)
                        val appSummary = if (task.assignedPackages.isEmpty()) {
                            "بدون تطبيق مخصص"
                        } else {
                            task.assignedPackages.joinToString("، ") { viewModel.getAppLabel(it) }
                        }
                        Text(appSummary, color = FocusTextMuted, fontSize = 11.sp)
                    }
                }
            }
        }
    }

    if (showAddCommitment) {
        var title by remember { mutableStateOf("") }
        var start by remember { mutableStateOf("14:00") }
        var end by remember { mutableStateOf("15:00") }

        AlertDialog(
            onDismissRequest = { showAddCommitment = false },
            containerColor = FocusNavyCard,
            title = { Text("إضافة التزام أو موعد", color = FocusTextLight) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("اسم الموعد") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = start,
                        onValueChange = { start = it },
                        label = { Text("وقت البداية (مثال 14:00)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = end,
                        onValueChange = { end = it },
                        label = { Text("وقت النهاية (مثال 15:00)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            viewModel.saveCommitment(
                                CommitmentBlock(
                                    title = title.trim(),
                                    startTime = start.trim(),
                                    endTime = end.trim(),
                                    isPrayer = false
                                )
                            )
                            showAddCommitment = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FocusGreen)
                ) {
                    Text("حفظ", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddCommitment = false }) {
                    Text("إلغاء", color = FocusTextMuted)
                }
            }
        )
    }
}

@Composable
fun TaskDetailScreen(
    taskId: String?,
    viewModel: FocusViewModel,
    onBack: () -> Unit,
    onPickTaskApps: (String) -> Unit,
    onStartTask: (FocusTask) -> Unit
) {
    val data by viewModel.appData.collectAsState()
    val existing = remember(taskId, data.tasks) {
        data.tasks.find { it.id == taskId }
    }

    val draftId = remember(taskId) { existing?.id ?: java.util.UUID.randomUUID().toString() }
    var title by remember(existing) { mutableStateOf(existing?.title ?: "") }
    var description by remember(existing) { mutableStateOf(existing?.description ?: "") }
    var duration by remember(existing) { mutableStateOf(existing?.durationMinutes ?: 30) }
    var startTime by remember(existing) {
        mutableStateOf(existing?.startTime ?: viewModel.repository.suggestNextFreeSlot(30))
    }
    var taskUrl by remember(existing) { mutableStateOf(existing?.taskUrl ?: "") }
    var strictness by remember(existing) {
        mutableStateOf(existing?.strictnessLevel ?: data.settings.defaultStrictness)
    }
    var status by remember(existing) { mutableStateOf(existing?.status ?: TaskStatus.PENDING) }
    val assignedPackages = existing?.assignedPackages ?: emptyList()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "رجوع", tint = FocusTextLight)
                }
                Text(
                    if (existing == null) "مهمة جديدة" else "تفاصيل المهمة",
                    color = FocusTextLight,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            if (existing != null) {
                IconButton(onClick = {
                    viewModel.deleteTask(existing.id)
                    onBack()
                }) {
                    Icon(Icons.Rounded.Delete, contentDescription = "حذف المهمة", tint = FocusDanger)
                }
            }
        }

        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("اسم المهمة") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("وصف اختياري") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )

        // Duration picker (strictly user-controlled)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(FocusNavyCard)
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("مدة المهمة (تحددها بنفسك)", color = FocusTextLight, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text("لن يغيرها التطبيق تلقائياً", color = FocusTextMuted, fontSize = 11.sp)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { duration = (duration - 5).coerceAtLeast(5) }) {
                    Icon(Icons.Rounded.Remove, contentDescription = null, tint = FocusTextLight)
                }
                Text("$duration دقيقة", color = FocusGreen, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                IconButton(onClick = { duration = (duration + 5).coerceAtMost(300) }) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = FocusTextLight)
                }
            }
        }

        OutlinedTextField(
            value = startTime,
            onValueChange = { startTime = it },
            label = { Text("وقت البداية المقترح (مثال: 16:30)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        // Dedicated Task App + Optional Task Direct Link
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(FocusNavyCard)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("التطبيق المخصص لتنفيذ المهمة", color = FocusTextLight, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                OutlinedButton(
                    onClick = {
                        // Ensure task is saved before picking apps so selection persists
                        val toSave = FocusTask(
                            id = draftId,
                            title = title.ifBlank { "مهمة بدون عنوان" },
                            description = description,
                            durationMinutes = duration,
                            startTime = startTime,
                            assignedPackages = assignedPackages,
                            taskUrl = taskUrl,
                            strictnessLevel = strictness,
                            status = status,
                            dateIso = existing?.dateIso ?: viewModel.repository.todayIso()
                        )
                        viewModel.saveTask(toSave)
                        onPickTaskApps(draftId)
                    },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Rounded.Apps, contentDescription = null, tint = FocusGreen, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("اختيار", color = FocusGreen, fontSize = 12.sp)
                }
            }
            Text(
                text = if (assignedPackages.isEmpty()) {
                    "لم يتم تحديد تطبيق مخصص بعد."
                } else {
                    assignedPackages.joinToString("، ") { viewModel.getAppLabel(it) }
                },
                color = FocusTextMuted,
                fontSize = 12.sp
            )

            OutlinedTextField(
                value = taskUrl,
                onValueChange = { taskUrl = it },
                label = { Text("رابط مباشر للمهمة (اختياري — مثال رابط فيديو أو درس)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = "ملاحظة تقنية: قيود أندرويد لا تسمح بضمان حظر كل المحتوى الداخلي داخل تطبيقات الطرف الثالث مثل YouTube، لذلك يساعدك الرابط المباشر + تقييد المقاطع القصيرة (Shorts) على البقاء داخل مهمتك فقط.",
                color = FocusTextMuted,
                fontSize = 11.sp,
                lineHeight = 16.sp
            )
        }

        // Strictness Level Picker
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(FocusNavyCard)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("مستوى الصرامة لهذه المهمة", color = FocusTextLight, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            StrictnessLevel.entries.forEach { level ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { strictness = level }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = strictness == level,
                        onClick = { strictness = level },
                        colors = RadioButtonDefaults.colors(selectedColor = FocusGreen)
                    )
                    Column {
                        Text(level.titleAr, color = FocusTextLight, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Text(level.descriptionAr, color = FocusTextMuted, fontSize = 11.sp)
                    }
                }
            }
        }

        // Action Buttons
        val buildTask = {
            FocusTask(
                id = draftId,
                title = title.trim().ifBlank { "مهمة بدون عنوان" },
                description = description.trim(),
                durationMinutes = duration,
                startTime = startTime.trim(),
                assignedPackages = assignedPackages,
                taskUrl = taskUrl.trim(),
                strictnessLevel = strictness,
                status = status,
                dateIso = existing?.dateIso ?: viewModel.repository.todayIso()
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = {
                    viewModel.saveTask(buildTask())
                    onBack()
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
            ) {
                Text("حفظ المهمة", color = FocusTextLight, fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = {
                    val saved = buildTask()
                    viewModel.saveTask(saved)
                    onStartTask(saved)
                },
                colors = ButtonDefaults.buttonColors(containerColor = FocusGreen),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White)
                Spacer(modifier = Modifier.width(4.dp))
                Text("ابدأ المهمة", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}
