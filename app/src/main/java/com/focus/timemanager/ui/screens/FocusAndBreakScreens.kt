package com.focus.timemanager.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.Launch
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focus.timemanager.focus.FocusForegroundService
import com.focus.timemanager.focus.FocusSessionManager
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
fun FocusScreen(
    viewModel: FocusViewModel,
    onBack: () -> Unit,
    onOpenBreak: () -> Unit,
    onOpenSchedule: () -> Unit
) {
    val context = LocalContext.current
    val session by viewModel.focusSession.collectAsState()
    var showStopConfirm by remember { mutableStateOf(false) }
    var showExtendDialog by remember { mutableStateOf(false) }
    var showRescheduleDialog by remember { mutableStateOf(false) }
    var extendMinutes by remember { mutableStateOf(15) }

    val progress = if (session.totalSeconds > 0) {
        session.remainingSeconds.toFloat() / session.totalSeconds.toFloat()
    } else 0f

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "رجوع", tint = FocusTextLight)
            }
            Text("وضع التركيز", color = FocusTextLight, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.width(48.dp))
        }

        if (!session.isRunning && !session.isTimeUp && !session.isOnBreak) {
            // Idle state - pick a task manually (never auto-starts)
            Spacer(modifier = Modifier.height(30.dp))
            Icon(Icons.Rounded.Shield, contentDescription = null, tint = FocusBlue, modifier = Modifier.size(64.dp))
            Text(
                "نظام التركيز متوقف حالياً",
                color = FocusTextLight,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                "لا يبدأ الحظر تلقائياً أبداً. اختر مهمة من جدولك واضغط «ابدأ المهمة» عندما تكون مستعداً.",
                color = FocusTextMuted,
                textAlign = TextAlign.Center,
                fontSize = 14.sp
            )
            Button(
                onClick = onOpenSchedule,
                colors = ButtonDefaults.buttonColors(containerColor = FocusGreen),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text("اختيار مهمة من الجدول", color = Color.White, fontWeight = FontWeight.Bold)
            }
            return
        }

        // Active task info badge
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(FocusNavyCard)
                .border(1.dp, FocusNavyBorder, RoundedCornerShape(18.dp))
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(session.strictnessLevel.titleAr, color = FocusGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                session.activeTaskTitle,
                color = FocusTextLight,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
        }

        // Circular Countdown
        Box(
            modifier = Modifier.size(230.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawArc(
                    color = FocusNavyCard,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = 18.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = if (session.isTimeUp) FocusAmber else FocusGreen,
                    startAngle = -90f,
                    sweepAngle = 360f * progress.coerceIn(0f, 1f),
                    useCenter = false,
                    style = Stroke(width = 18.dp.toPx(), cap = StrokeCap.Round)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = FocusForegroundService.formatSeconds(session.remainingSeconds),
                    color = FocusTextLight,
                    fontSize = 42.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = if (session.isTimeUp) "انتهى الوقت!" else "متبقي للتركيز",
                    color = if (session.isTimeUp) FocusAmber else FocusTextMuted,
                    fontSize = 14.sp
                )
            }
        }

        // Time-Up Decision Card (Requirement 11: NEVER auto-decide!)
        if (session.isTimeUp) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(FocusNavyCard)
                    .border(1.dp, FocusAmber.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "انتهت مدة المهمة — ما قرارك؟",
                    color = FocusTextLight,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
                Button(
                    onClick = {
                        viewModel.completeActiveTask()
                        onBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FocusGreen),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text("1. أنهيت المهمة", color = Color.White, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { showExtendDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text("2. أحتاج إلى وقت إضافي", color = FocusTextLight, fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = { showRescheduleDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text("3. لم أنجزها، انقلها إلى وقت آخر", color = FocusAmber, fontWeight = FontWeight.SemiBold)
                }
            }
        } else {
            // Launch assigned task app button
            if (session.assignedPackages.isNotEmpty() || session.taskUrl.isNotBlank()) {
                Button(
                    onClick = { FocusSessionManager.launchAssignedTaskAppOrUrl(context) },
                    colors = ButtonDefaults.buttonColors(containerColor = FocusBlue),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Icon(Icons.Rounded.Launch, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("فتح التطبيق المخصص للمهمة", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }

            // Take a Break Button
            OutlinedButton(
                onClick = onOpenBreak,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Icon(Icons.Rounded.Coffee, contentDescription = null, tint = FocusGreen)
                Spacer(modifier = Modifier.width(8.dp))
                Text("أخذ فترة راحة", color = FocusTextLight, fontWeight = FontWeight.SemiBold)
            }

            // Stop Strictness Button (Requires confirmation dialog, NO PIN!)
            TextButton(
                onClick = { showStopConfirm = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.StopCircle, contentDescription = null, tint = FocusDanger)
                Spacer(modifier = Modifier.width(6.dp))
                Text("إيقاف الصرامة", color = FocusDanger, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            }
        }
    }

    // Requirement 12: Exact confirmation dialog for stopping strictness
    if (showStopConfirm) {
        AlertDialog(
            onDismissRequest = { showStopConfirm = false },
            containerColor = FocusNavyCard,
            title = {
                Text("هل أنت متأكد من إيقاف وضع التركيز؟", color = FocusTextLight, fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    "سيتم إيقاف نظام الصرامة مؤقتاً والعودة إلى الاستخدام العادي.",
                    color = FocusTextMuted
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showStopConfirm = false
                        viewModel.stopStrictnessConfirmed()
                        onBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FocusDanger)
                ) {
                    Text("نعم، أوقف الصرامة", color = Color.White)
                }
            },
            dismissButton = {
                Button(
                    onClick = { showStopConfirm = false },
                    colors = ButtonDefaults.buttonColors(containerColor = FocusGreen)
                ) {
                    Text("العودة إلى المهمة", color = Color.White)
                }
            }
        )
    }

    // Extend Task Dialog (user chooses exact minutes)
    if (showExtendDialog) {
        AlertDialog(
            onDismissRequest = { showExtendDialog = false },
            containerColor = FocusNavyCard,
            title = { Text("تحديد مدة التمديد", color = FocusTextLight) },
            text = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { extendMinutes = (extendMinutes - 5).coerceAtLeast(5) }) {
                        Icon(Icons.Rounded.Remove, contentDescription = null, tint = FocusTextLight)
                    }
                    Text("$extendMinutes دقيقة", color = FocusGreen, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    IconButton(onClick = { extendMinutes = (extendMinutes + 5).coerceAtMost(120) }) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = FocusTextLight)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showExtendDialog = false
                        viewModel.extendActiveTask(extendMinutes)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FocusGreen)
                ) {
                    Text("تمديد الآن", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExtendDialog = false }) {
                    Text("إلغاء", color = FocusTextMuted)
                }
            }
        )
    }

    // Reschedule Dialog (AI suggests free slot & asks user approval)
    if (showRescheduleDialog) {
        val suggestedSlot = remember(session.activeTaskId) {
            viewModel.repository.suggestNextFreeSlot(
                durationMinutes = (session.totalSeconds / 60).coerceAtLeast(15),
                excludeTaskId = session.activeTaskId
            )
        }
        AlertDialog(
            onDismissRequest = { showRescheduleDialog = false },
            containerColor = FocusNavyCard,
            title = { Text("نقل المهمة إلى وقت آخر", color = FocusTextLight) },
            text = {
                Text(
                    "يقترح المساعد نقل المهمة إلى الساعة $suggestedSlot (متاح وبعيد عن أوقات الصلاة والالتزامات). هل توافق؟",
                    color = FocusTextMuted
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRescheduleDialog = false
                        viewModel.rescheduleActiveTask(suggestedSlot)
                        onBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FocusGreen)
                ) {
                    Text("نعم، انقلها", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRescheduleDialog = false }) {
                    Text("إلغاء", color = FocusTextMuted)
                }
            }
        )
    }
}

@Composable
fun BreakScreen(
    viewModel: FocusViewModel,
    onReturnToTask: () -> Unit,
    onBackHome: () -> Unit
) {
    val session by viewModel.focusSession.collectAsState()
    var chosenBreakMinutes by remember { mutableStateOf(10) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(84.dp)
                .clip(CircleShape)
                .background(FocusBlue.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Coffee, contentDescription = null, tint = FocusGreen, modifier = Modifier.size(44.dp))
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = when {
                session.breakFinished -> "انتهت فترة الراحة"
                session.isOnBreak -> "أنت الآن في فترة راحة"
                else -> "حدد مدة راحتك بنفسك"
            },
            color = FocusTextLight,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = when {
                session.breakFinished -> "نظام الصرامة لا يزال متوقفاً حتى تضغط بنفسك للعودة إلى المهمة."
                session.isOnBreak -> "يمكنك استخدام تطبيقاتك بحرية الآن، ولن يعود الحظر تلقائياً بعد انتهاء الراحة."
                else -> "لا نفرض عليك مدة راحة محددة. اختر الدقائق التي تناسبك:"
            },
            color = FocusTextMuted,
            fontSize = 14.sp,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        if (session.isOnBreak) {
            Text(
                text = FocusForegroundService.formatSeconds(session.breakRemainingSeconds),
                color = FocusGreen,
                fontSize = 46.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.height(28.dp))
            Button(
                onClick = {
                    viewModel.endBreakAndReturn()
                    onReturnToTask()
                },
                colors = ButtonDefaults.buttonColors(containerColor = FocusGreen),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(54.dp)
            ) {
                Text("إنهاء الراحة مبكراً والعودة إلى المهمة", color = Color.White, fontWeight = FontWeight.Bold)
            }
        } else if (session.breakFinished) {
            Button(
                onClick = {
                    viewModel.endBreakAndReturn()
                    onReturnToTask()
                },
                colors = ButtonDefaults.buttonColors(containerColor = FocusGreen),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(54.dp)
            ) {
                Text("ابدأ المهمة التالية / العودة للتركيز", color = Color.White, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onBackHome,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("العودة إلى الرئيسية", color = FocusTextLight)
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { chosenBreakMinutes = (chosenBreakMinutes - 5).coerceAtLeast(1) }) {
                    Icon(Icons.Rounded.Remove, contentDescription = null, tint = FocusTextLight)
                }
                Text("$chosenBreakMinutes دقيقة", color = FocusGreen, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                IconButton(onClick = { chosenBreakMinutes = (chosenBreakMinutes + 5).coerceAtMost(90) }) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = FocusTextLight)
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = { viewModel.startBreak(chosenBreakMinutes) },
                colors = ButtonDefaults.buttonColors(containerColor = FocusGreen),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(54.dp)
            ) {
                Text("بدء الراحة الآن", color = Color.White, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onReturnToTask,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("العودة إلى المهمة", color = FocusTextLight)
            }
        }
    }
}

@Composable
fun BlockPreviewScreen(onBack: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(FocusNavyBg, Color(0xFF0F1E3A), FocusNavyBg)))
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(92.dp)
                    .clip(CircleShape)
                    .background(FocusGreen.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Shield, contentDescription = null, tint = FocusGreen, modifier = Modifier.size(48.dp))
            }
            Spacer(modifier = Modifier.height(24.dp))
            Text("عد إلى مهمتك!", color = FocusTextLight, fontSize = 30.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                "أنت الآن في وقت التركيز. لا تجعل التطبيقات تسرق وقتك.",
                color = FocusTextMuted,
                fontSize = 17.sp,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(32.dp))
            Button(
                onClick = onBack,
                colors = ButtonDefaults.buttonColors(containerColor = FocusGreen),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(56.dp)
            ) {
                Text("العودة إلى المهمة", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
