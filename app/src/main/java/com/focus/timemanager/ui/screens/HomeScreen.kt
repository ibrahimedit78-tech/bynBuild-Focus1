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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focus.timemanager.data.FocusTask
import com.focus.timemanager.data.TaskStatus
import com.focus.timemanager.focus.FocusForegroundService
import com.focus.timemanager.ui.FocusViewModel
import com.focus.timemanager.ui.theme.FocusAmber
import com.focus.timemanager.ui.theme.FocusBlue
import com.focus.timemanager.ui.theme.FocusGreen
import com.focus.timemanager.ui.theme.FocusNavyBorder
import com.focus.timemanager.ui.theme.FocusNavyCard
import com.focus.timemanager.ui.theme.FocusTextLight
import com.focus.timemanager.ui.theme.FocusTextMuted

@Composable
fun HomeScreen(
    viewModel: FocusViewModel,
    onOpenFocus: () -> Unit,
    onOpenAssistant: () -> Unit,
    onOpenChatAdd: () -> Unit,
    onOpenSchedule: () -> Unit,
    onOpenTaskDetail: (String) -> Unit,
    onOpenRoutine: () -> Unit
) {
    val data by viewModel.appData.collectAsState()
    val session by viewModel.focusSession.collectAsState()
    val todayTasks = viewModel.repository.getTodayTasks()
    val completedCount = todayTasks.count { it.status == TaskStatus.COMPLETED }
    val remainingTasks = todayTasks.filter { it.status != TaskStatus.COMPLETED }
    val currentOrNextTask: FocusTask? = todayTasks.firstOrNull { it.id == session.activeTaskId }
        ?: remainingTasks.firstOrNull()

    val greetingName = data.settings.userName.ifBlank { "صديقي" }
    val showRoutineBanner = data.settings.memoryEnabled &&
        data.routines.any { it.isEnabled } &&
        data.settings.lastRoutinePromptDate != viewModel.repository.todayIso()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Header: Greeting + Date + Strictness Indicator
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "أهلاً، $greetingName",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = FocusTextLight
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = viewModel.repository.todayArabicDisplay(),
                    fontSize = 13.sp,
                    color = FocusTextMuted
                )
            }

            // Strictness Status Pill
            val isStrictActive = session.isRunning && !session.isOnBreak
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        if (isStrictActive) FocusGreen.copy(alpha = 0.18f)
                        else FocusNavyCard
                    )
                    .border(
                        1.dp,
                        if (isStrictActive) FocusGreen else FocusNavyBorder,
                        RoundedCornerShape(20.dp)
                    )
                    .clickable { onOpenFocus() }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (isStrictActive) FocusGreen else FocusTextMuted)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = when {
                        session.isOnBreak -> "في راحة"
                        isStrictActive -> "الصرامة: نشط"
                        else -> "الصرامة: متوقف"
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isStrictActive) FocusGreen else FocusTextMuted
                )
            }
        }

        // 2. Morning Routine Reminder Banner (if new day)
        if (showRoutineBanner) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(FocusBlue.copy(alpha = 0.16f))
                    .border(1.dp, FocusBlue.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "بداية يوم جديد! لديك ${data.routines.count { it.isEnabled }} مهام في روتينك المعتاد.",
                    color = FocusTextLight,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )
                Text(
                    text = "هل تريد إضافتها لجدول اليوم أو تعديلها؟",
                    color = FocusTextMuted,
                    fontSize = 12.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val ids = data.routines.filter { it.isEnabled }.map { it.id }.toSet()
                            viewModel.repository.importRoutinesForToday(ids)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = FocusGreen),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("إضافة الروتين لليوم", fontSize = 12.sp, color = Color.White)
                    }
                    OutlinedButton(
                        onClick = onOpenRoutine,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("تعديل الروتين", fontSize = 12.sp, color = FocusTextLight)
                    }
                    TextButton(onClick = { viewModel.repository.dismissRoutinePromptForToday() }) {
                        Text("تجاهل", fontSize = 12.sp, color = FocusTextMuted)
                    }
                }
            }
        }

        // 3. Summary Stats Row (Completed vs Remaining)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatCard(
                modifier = Modifier.weight(1f),
                label = "المهام المكتملة",
                value = "$completedCount",
                accent = FocusGreen
            )
            StatCard(
                modifier = Modifier.weight(1f),
                label = "المهام المتبقية",
                value = "${remainingTasks.size}",
                accent = FocusBlue
            )
            StatCard(
                modifier = Modifier.weight(1f),
                label = "إجمالي اليوم",
                value = "${todayTasks.size}",
                accent = FocusAmber
            )
        }

        // 4. Current Task Card + Primary Start Focus Button
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(FocusNavyCard)
                .border(1.dp, FocusNavyBorder, RoundedCornerShape(20.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (session.isRunning) "المهمة قيد التنفيذ الآن" else "المهمة الحالية المقترحة",
                    color = FocusTextMuted,
                    fontSize = 13.sp
                )
                if (session.isRunning) {
                    Text(
                        text = FocusForegroundService.formatSeconds(session.remainingSeconds),
                        color = FocusGreen,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            }

            if (currentOrNextTask != null) {
                Text(
                    text = currentOrNextTask.title,
                    color = FocusTextLight,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "المدة: ${currentOrNextTask.durationMinutes} دقيقة",
                        color = FocusTextMuted,
                        fontSize = 13.sp
                    )
                    Text(
                        text = "• الساعة ${currentOrNextTask.startTime}",
                        color = FocusTextMuted,
                        fontSize = 13.sp
                    )
                }
                Text(
                    text = currentOrNextTask.strictnessLevel.titleAr,
                    color = FocusBlue,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )

                Button(
                    onClick = {
                        if (!session.isRunning && !session.isOnBreak) {
                            viewModel.startTaskFocus(currentOrNextTask)
                        }
                        onOpenFocus()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (session.isRunning) "متابعة شاشة التركيز" else "ابدأ التركيز",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            } else {
                Text(
                    text = "لا توجد مهام مجدولة حالياً",
                    color = FocusTextLight,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "تحدث مع المساعد الذكي أو أضف مهامك لترتيب يومك.",
                    color = FocusTextMuted,
                    fontSize = 13.sp
                )
                Button(
                    onClick = onOpenChatAdd,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("إضافة مهام بالمحادثة", fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }

        // 5. Quick Access to AI Assistant
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(FocusNavyCard)
                .border(1.dp, FocusBlue.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                .clickable { onOpenAssistant() }
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(FocusBlue.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = FocusBlue)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        "مساعد الذكاء الاصطناعي",
                        color = FocusTextLight,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Text(
                        "تحدث كتابةً أو صوتاً لتنظيم يومك أو تعديل جدولك",
                        color = FocusTextMuted,
                        fontSize = 12.sp
                    )
                }
            }
            Text("فتح", color = FocusGreen, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }

        // 6. Today's Schedule Preview
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "جدول اليوم",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = FocusTextLight
            )
            TextButton(onClick = onOpenSchedule) {
                Text("عرض الكل", color = FocusGreen)
            }
        }

        if (todayTasks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(FocusNavyCard)
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("جدول اليوم فارغ حالياً.", color = FocusTextMuted, fontSize = 14.sp)
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                todayTasks.take(5).forEach { task ->
                    HomeTaskRow(
                        task = task,
                        onClick = { onOpenTaskDetail(task.id) }
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun StatCard(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    accent: Color
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(FocusNavyCard)
            .border(1.dp, FocusNavyBorder, RoundedCornerShape(16.dp))
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = accent)
        Spacer(modifier = Modifier.height(4.dp))
        Text(label, fontSize = 11.sp, color = FocusTextMuted)
    }
}

@Composable
private fun HomeTaskRow(task: FocusTask, onClick: () -> Unit) {
    val done = task.status == TaskStatus.COMPLETED
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(FocusNavyCard)
            .border(1.dp, FocusNavyBorder, RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(
                imageVector = if (done) Icons.Rounded.CheckCircle else Icons.Rounded.Schedule,
                contentDescription = null,
                tint = if (done) FocusGreen else FocusBlue,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = task.title,
                    color = if (done) FocusTextMuted else FocusTextLight,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp
                )
                Text(
                    text = "${task.startTime} • ${task.durationMinutes} دقيقة • ${task.status.titleAr}",
                    color = FocusTextMuted,
                    fontSize = 12.sp
                )
            }
        }
        Icon(
            imageVector = Icons.Rounded.Shield,
            contentDescription = null,
            tint = when (task.strictnessLevel.levelNumber) {
                3 -> FocusGreen
                2 -> FocusBlue
                else -> FocusTextMuted
            },
            modifier = Modifier.size(18.dp)
        )
    }
}
