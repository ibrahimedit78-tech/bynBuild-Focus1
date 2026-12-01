package com.focus.timemanager.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focus.timemanager.data.AiProposal
import com.focus.timemanager.data.ChatMessage
import com.focus.timemanager.data.FocusTask
import com.focus.timemanager.data.ProposalStatus
import com.focus.timemanager.focus.PermissionHelper
import com.focus.timemanager.ui.FocusViewModel
import com.focus.timemanager.ui.theme.FocusAmber
import com.focus.timemanager.ui.theme.FocusBlue
import com.focus.timemanager.ui.theme.FocusGreen
import com.focus.timemanager.ui.theme.FocusNavyBg
import com.focus.timemanager.ui.theme.FocusNavyBorder
import com.focus.timemanager.ui.theme.FocusNavyCard
import com.focus.timemanager.ui.theme.FocusTextLight
import com.focus.timemanager.ui.theme.FocusTextMuted

@Composable
fun AssistantScreen(
    viewModel: FocusViewModel,
    onRequestMic: () -> Unit,
    onOpenChatTaskAdd: () -> Unit
) {
    val context = LocalContext.current
    val data by viewModel.appData.collectAsState()
    val isThinking by viewModel.isAiThinking.collectAsState()
    val isListening by viewModel.voiceManager.isListening.collectAsState()
    val voiceError by viewModel.voiceManager.voiceError.collectAsState()
    var input by remember { mutableStateOf("") }

    val quickPrompts = listOf(
        "اليوم أشعر بالتعب، خفف جدولي.",
        "لدي اختبار غداً، أعطني وقتاً إضافياً للمذاكرة.",
        "انتهيت من واجباتي، ما المهمة التالية؟",
        "غداً لدي موعد، أعد ترتيب يومي.",
        "اعرض مهام روتيني اليومي."
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Top header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(FocusNavyCard)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    "مساعد FOCUS الذكي",
                    color = FocusTextLight,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "لا يُعتمد أي تعديل على جدولك إلا بموافقتك",
                    color = FocusTextMuted,
                    fontSize = 12.sp
                )
            }
            OutlinedButton(
                onClick = onOpenChatTaskAdd,
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("إضافة مهام", color = FocusGreen, fontSize = 12.sp)
            }
        }

        // Quick command chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            quickPrompts.forEach { prompt ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(FocusNavyCard)
                        .border(1.dp, FocusNavyBorder, RoundedCornerShape(16.dp))
                        .clickable { viewModel.sendAiMessage(prompt) }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(prompt, color = FocusTextLight, fontSize = 12.sp)
                }
            }
        }

        if (!voiceError.isNullOrBlank()) {
            Text(
                text = voiceError ?: "",
                color = FocusAmber,
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }

        // Chat messages
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(data.chatMessages, key = { it.id }) { message ->
                ChatBubbleItem(
                    message = message,
                    onSpeak = { viewModel.voiceManager.speak(message.text) },
                    onApprove = { edited -> viewModel.approveProposal(message.id, edited) },
                    onReject = { viewModel.rejectProposal(message.id) }
                )
            }
            if (isThinking) {
                item {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = FocusGreen
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("جاري تحليل طلبك...", color = FocusTextMuted, fontSize = 13.sp)
                    }
                }
            }
        }

        // Input bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(FocusNavyCard)
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = {
                    if (isListening) {
                        viewModel.voiceManager.stopListening()
                    } else if (!PermissionHelper.hasAudioPermission(context)) {
                        onRequestMic()
                    } else {
                        viewModel.voiceManager.startListening { recognized ->
                            input = recognized
                            viewModel.sendAiMessage(recognized)
                            input = ""
                        }
                    }
                },
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(if (isListening) FocusGreen else FocusBlue.copy(alpha = 0.2f))
            ) {
                Icon(
                    imageVector = if (isListening) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                    contentDescription = "تحدث",
                    tint = Color.White
                )
            }

            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("اكتب مهامك أو سؤالك هنا...", color = FocusTextMuted, fontSize = 13.sp) },
                modifier = Modifier.weight(1f),
                maxLines = 3
            )

            IconButton(
                onClick = {
                    if (input.isNotBlank()) {
                        viewModel.sendAiMessage(input)
                        input = ""
                    }
                },
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(FocusGreen)
            ) {
                Icon(Icons.Rounded.Send, contentDescription = "إرسال", tint = Color.White)
            }
        }
    }
}

@Composable
private fun ChatBubbleItem(
    message: ChatMessage,
    onSpeak: () -> Unit,
    onApprove: (List<FocusTask>?) -> Unit,
    onReject: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (message.isUser) Alignment.Start else Alignment.End
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .clip(RoundedCornerShape(16.dp))
                .background(if (message.isUser) FocusBlue.copy(alpha = 0.24f) else FocusNavyCard)
                .border(
                    1.dp,
                    if (message.isUser) FocusBlue.copy(alpha = 0.5f) else FocusNavyBorder,
                    RoundedCornerShape(16.dp)
                )
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = message.text,
                    color = FocusTextLight,
                    fontSize = 14.sp,
                    lineHeight = 22.sp,
                    modifier = Modifier.weight(1f)
                )
                if (!message.isUser) {
                    IconButton(onClick = onSpeak, modifier = Modifier.size(28.dp)) {
                        Icon(
                            Icons.Rounded.VolumeUp,
                            contentDescription = "استماع",
                            tint = FocusTextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            val proposal = message.proposal
            if (proposal != null) {
                Spacer(modifier = Modifier.height(10.dp))
                ProposalCard(
                    proposal = proposal,
                    onApprove = onApprove,
                    onReject = onReject
                )
            }
        }
    }
}

@Composable
private fun ProposalCard(
    proposal: AiProposal,
    onApprove: (List<FocusTask>?) -> Unit,
    onReject: () -> Unit
) {
    val editableTasks = remember(proposal.id) {
        mutableStateListOf<FocusTask>().apply { addAll(proposal.tasksToAdd) }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(FocusNavyBg)
            .border(1.dp, FocusGreen.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "اقتراح بانتظار موافقتك: ${proposal.summary}",
            color = FocusGreen,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp
        )

        if (proposal.needsDurationReview && proposal.status == ProposalStatus.PENDING) {
            Text(
                text = "اضبط مدة كل مهمة بما يناسبك قبل الاعتماد:",
                color = FocusAmber,
                fontSize = 12.sp
            )
        }

        editableTasks.forEachIndexed { idx, task ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(task.title, color = FocusTextLight, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Text("الساعة ${task.startTime}", color = FocusTextMuted, fontSize = 11.sp)
                }
                if (proposal.status == ProposalStatus.PENDING) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                val next = (task.durationMinutes - 5).coerceAtLeast(5)
                                editableTasks[idx] = task.copy(durationMinutes = next)
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = null, tint = FocusTextLight)
                        }
                        Text("${task.durationMinutes} د", color = FocusGreen, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        IconButton(
                            onClick = {
                                val next = (task.durationMinutes + 5).coerceAtMost(240)
                                editableTasks[idx] = task.copy(durationMinutes = next)
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = FocusTextLight)
                        }
                    }
                } else {
                    Text("${task.durationMinutes} د", color = FocusTextMuted, fontSize = 12.sp)
                }
            }
        }

        proposal.tasksToUpdate.forEach { upd ->
            Text(
                text = "• ${upd.title} → الساعة ${upd.startTime} (${upd.strictnessLevel.titleAr})",
                color = FocusTextMuted,
                fontSize = 12.sp
            )
        }

        when (proposal.status) {
            ProposalStatus.PENDING -> {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            onApprove(if (editableTasks.isNotEmpty()) editableTasks.toList() else null)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = FocusGreen),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("اعتماد", color = Color.White, fontSize = 13.sp)
                    }
                    OutlinedButton(
                        onClick = onReject,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp), tint = FocusTextMuted)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("رفض", color = FocusTextMuted, fontSize = 13.sp)
                    }
                }
            }
            ProposalStatus.APPROVED -> {
                Text("تم الاعتماد وإضافته للجدول ✅", color = FocusGreen, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
            ProposalStatus.REJECTED -> {
                Text("تم إلغاء الاقتراح", color = FocusTextMuted, fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun ChatTaskAddScreen(
    viewModel: FocusViewModel,
    onRequestMic: () -> Unit,
    onBack: () -> Unit,
    onSaved: () -> Unit
) {
    val context = LocalContext.current
    val data by viewModel.appData.collectAsState()
    val isListening by viewModel.voiceManager.isListening.collectAsState()
    var rawText by remember { mutableStateOf("") }
    val drafts = remember { mutableStateListOf<FocusTask>() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "رجوع", tint = FocusTextLight)
            }
            Text(
                "إضافة المهام بالمحادثة",
                color = FocusTextLight,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Text(
            text = "اكتب أو تحدث بمهام يومك بشكل طبيعي، ثم اضبط مدة كل مهمة بنفسك قبل اعتماد الجدول.",
            color = FocusTextMuted,
            fontSize = 13.sp
        )

        OutlinedTextField(
            value = rawText,
            onValueChange = { rawText = it },
            placeholder = {
                Text(
                    "مثال: اليوم عندي واجبات رياضيات 45 دقيقة، وحفظ قرآن 30 دقيقة، وقراءة قصة إنجليزية 20 دقيقة",
                    color = FocusTextMuted,
                    fontSize = 13.sp
                )
            },
            minLines = 3,
            modifier = Modifier.fillMaxWidth()
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = {
                    val parsed = viewModel.aiEngine.parseTasksFromArabicText(
                        rawText,
                        data.settings.defaultStrictness
                    )
                    val scheduled = viewModel.repository.scheduleDraftTasks(parsed.map { it.first })
                    drafts.clear()
                    drafts.addAll(scheduled)
                },
                colors = ButtonDefaults.buttonColors(containerColor = FocusBlue),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text("تحليل المهام", color = Color.White, fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = {
                    if (isListening) {
                        viewModel.voiceManager.stopListening()
                    } else if (!PermissionHelper.hasAudioPermission(context)) {
                        onRequestMic()
                    } else {
                        viewModel.voiceManager.startListening { spoken ->
                            rawText = spoken
                            val parsed = viewModel.aiEngine.parseTasksFromArabicText(
                                spoken,
                                data.settings.defaultStrictness
                            )
                            val scheduled = viewModel.repository.scheduleDraftTasks(parsed.map { it.first })
                            drafts.clear()
                            drafts.addAll(scheduled)
                        }
                    }
                },
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    if (isListening) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                    contentDescription = null,
                    tint = FocusGreen
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (isListening) "إيقاف" else "تحدث", color = FocusTextLight)
            }
        }

        if (drafts.isNotEmpty()) {
            Text(
                "راجع المهام واضبط مدتها بنفسك:",
                color = FocusGreen,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )

            drafts.forEachIndexed { idx, task ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(FocusNavyCard)
                        .border(1.dp, FocusNavyBorder, RoundedCornerShape(14.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(task.title, color = FocusTextLight, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        IconButton(onClick = { drafts.removeAt(idx) }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = "حذف", tint = FocusTextMuted)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("الوقت المقترح: ${task.startTime}", color = FocusTextMuted, fontSize = 13.sp)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    drafts[idx] = task.copy(durationMinutes = (task.durationMinutes - 5).coerceAtLeast(5))
                                },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = null, tint = FocusTextLight)
                            }
                            Text("${task.durationMinutes} دقيقة", color = FocusGreen, fontWeight = FontWeight.Bold)
                            IconButton(
                                onClick = {
                                    drafts[idx] = task.copy(durationMinutes = (task.durationMinutes + 5).coerceAtMost(240))
                                },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, tint = FocusTextLight)
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    viewModel.repository.addTasks(drafts.toList())
                    onSaved()
                },
                colors = ButtonDefaults.buttonColors(containerColor = FocusGreen),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text("اعتماد وإضافة للجدول اليومي", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
    }
}
