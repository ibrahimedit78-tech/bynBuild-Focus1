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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focus.timemanager.data.RoutineItem
import com.focus.timemanager.data.StrictnessLevel
import com.focus.timemanager.focus.PermissionHelper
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
fun AllowedAppsScreen(
    mode: String, // "essential" or taskId
    viewModel: FocusViewModel,
    onBack: () -> Unit
) {
    val data by viewModel.appData.collectAsState()
    val installedApps by viewModel.installedApps.collectAsState()
    var query by remember { mutableStateOf("") }

    val isEssentialMode = mode == "essential"
    val targetTask = if (!isEssentialMode) data.tasks.find { it.id == mode } else null
    val initialSelection = if (isEssentialMode) {
        data.settings.essentialAllowedPackages.toSet()
    } else {
        targetTask?.assignedPackages?.toSet() ?: emptySet()
    }
    var selected by remember(initialSelection) { mutableStateOf(initialSelection) }

    val filtered = remember(installedApps, query) {
        if (query.isBlank()) installedApps
        else installedApps.filter {
            it.label.contains(query, ignoreCase = true) ||
                it.packageName.contains(query, ignoreCase = true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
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
                Column {
                    Text(
                        if (isEssentialMode) "التطبيقات المهمة المسموحة دائماً"
                        else "تطبيقات مهمة: ${targetTask?.title.orEmpty()}",
                        color = FocusTextLight,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )
                    Text(
                        "المحدد: ${selected.size} تطبيق",
                        color = FocusGreen,
                        fontSize = 12.sp
                    )
                }
            }
            IconButton(onClick = { viewModel.refreshInstalledApps() }) {
                Icon(Icons.Rounded.Refresh, contentDescription = "تحديث", tint = FocusTextMuted)
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("ابحث عن تطبيق مثبت على هاتفك...", color = FocusTextMuted) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filtered, key = { it.packageName }) { app ->
                val isChecked = app.packageName in selected
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(FocusNavyCard)
                        .border(
                            1.dp,
                            if (isChecked) FocusGreen else FocusNavyBorder,
                            RoundedCornerShape(12.dp)
                        )
                        .clickable {
                            selected = if (isChecked) selected - app.packageName else selected + app.packageName
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(app.label, color = FocusTextLight, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                        Text(app.packageName, color = FocusTextMuted, fontSize = 11.sp)
                    }
                    Checkbox(
                        checked = isChecked,
                        onCheckedChange = { checked ->
                            selected = if (checked) selected + app.packageName else selected - app.packageName
                        },
                        colors = CheckboxDefaults.colors(checkedColor = FocusGreen)
                    )
                }
            }
        }

        Button(
            onClick = {
                if (isEssentialMode) {
                    viewModel.updateSettings { it.copy(essentialAllowedPackages = selected.toList()) }
                } else if (targetTask != null) {
                    viewModel.saveTask(targetTask.copy(assignedPackages = selected.toList()))
                }
                onBack()
            },
            colors = ButtonDefaults.buttonColors(containerColor = FocusGreen),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) {
            Text("حفظ القائمة المسموحة", color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun RoutineScreen(
    viewModel: FocusViewModel,
    onImportedToSchedule: () -> Unit
) {
    val data by viewModel.appData.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }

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
                Text("الروتين اليومي والذاكرة", color = FocusTextLight, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text("مهامك المعتادة التي يتذكرها المساعد تلقائياً", color = FocusTextMuted, fontSize = 12.sp)
            }
            Button(
                onClick = { showAddDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = FocusGreen),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                Text("إضافة", color = Color.White, fontSize = 12.sp)
            }
        }

        if (data.routines.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(FocusNavyCard)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("لا توجد مهام في الروتين اليومي حالياً.", color = FocusTextMuted)
            }
        } else {
            data.routines.forEach { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(FocusNavyCard)
                        .border(1.dp, FocusNavyBorder, RoundedCornerShape(14.dp))
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.title, color = FocusTextLight, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(
                            "${item.defaultDurationMinutes} دقيقة • الوقت المفضل ${item.preferredStartTime}",
                            color = FocusTextMuted,
                            fontSize = 12.sp
                        )
                        Text(item.strictnessLevel.titleAr, color = FocusBlue, fontSize = 11.sp)
                    }
                    Switch(
                        checked = item.isEnabled,
                        onCheckedChange = { viewModel.saveRoutine(item.copy(isEnabled = it)) },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = FocusGreen)
                    )
                    IconButton(onClick = { viewModel.deleteRoutine(item.id) }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "حذف", tint = FocusTextMuted)
                    }
                }
            }

            Button(
                onClick = {
                    val activeIds = data.routines.filter { it.isEnabled }.map { it.id }.toSet()
                    viewModel.repository.importRoutinesForToday(activeIds)
                    onImportedToSchedule()
                },
                colors = ButtonDefaults.buttonColors(containerColor = FocusBlue),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("إضافة الروتين المفعّل لجدول اليوم", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }

    if (showAddDialog) {
        var title by remember { mutableStateOf("") }
        var durationText by remember { mutableStateOf("30") }
        var start by remember { mutableStateOf("16:00") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = FocusNavyCard,
            title = { Text("إضافة مهمة إلى الروتين اليومي", color = FocusTextLight) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("اسم المهمة") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = durationText,
                        onValueChange = { durationText = it.filter { c -> c.isDigit() } },
                        label = { Text("المدة بالدقائق") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = start,
                        onValueChange = { start = it },
                        label = { Text("الوقت المفضل (مثال 17:00)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            viewModel.saveRoutine(
                                RoutineItem(
                                    title = title.trim(),
                                    defaultDurationMinutes = durationText.toIntOrNull()?.coerceIn(5, 240) ?: 30,
                                    preferredStartTime = start.trim().ifBlank { "16:00" },
                                    strictnessLevel = data.settings.defaultStrictness
                                )
                            )
                            showAddDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FocusGreen)
                ) {
                    Text("حفظ", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("إلغاء", color = FocusTextMuted)
                }
            }
        )
    }
}

@Composable
fun SettingsScreen(
    viewModel: FocusViewModel,
    onRequestNotifications: () -> Unit,
    onRequestMic: () -> Unit,
    onOpenEssentialApps: () -> Unit,
    onOpenRoutine: () -> Unit,
    onOpenBlockPreview: () -> Unit
) {
    val context = LocalContext.current
    val data by viewModel.appData.collectAsState()
    val settings = data.settings

    var apiBaseUrl by remember(settings.aiApiBaseUrl) { mutableStateOf(settings.aiApiBaseUrl) }
    var apiModel by remember(settings.aiModel) { mutableStateOf(settings.aiModel) }
    var apiKeyInput by remember { mutableStateOf(viewModel.repository.secureKeyStore.getApiKey()) }
    var apiSavedMessage by remember { mutableStateOf(false) }
    var showClearDataDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("الإعدادات والصلاحيات", color = FocusTextLight, fontSize = 24.sp, fontWeight = FontWeight.Bold)

        // 1. Monitoring Permissions
        SettingsSectionCard("صلاحيات مراقبة التطبيقات والتركيز") {
            Text(
                "نشرح لك سبب كل صلاحية قبل طلبها. جميع الصلاحيات تُستخدم محلياً فقط أثناء جلسة التركيز النشطة:",
                color = FocusTextMuted,
                fontSize = 12.sp
            )
            PermRow(
                title = "خدمة إمكانية الوصول (Accessibility)",
                desc = "لرصد التطبيق المفتوح فورياً وتنفيذ مستويات الصرامة وتقييد Shorts اختيارياً.",
                granted = PermissionHelper.isAccessibilityEnabled(context),
                onGrant = { PermissionHelper.openAccessibilitySettings(context) }
            )
            PermRow(
                title = "الوصول لبيانات الاستخدام (Usage Access)",
                desc = "طبقة دعم إضافية لمراقبة التطبيقات أثناء التركيز.",
                granted = PermissionHelper.hasUsageStatsPermission(context),
                onGrant = { PermissionHelper.openUsageAccessSettings(context) }
            )
            PermRow(
                title = "العرض فوق التطبيقات (Overlay)",
                desc = "لعرض شاشة «عد إلى مهمتك!» فوق التطبيقات غير المسموحة.",
                granted = PermissionHelper.hasOverlayPermission(context),
                onGrant = { PermissionHelper.openOverlaySettings(context) }
            )
            PermRow(
                title = "الإشعارات",
                desc = "لإظهار مؤقت التركيز وتنبيهات الانتهاء والمستوى الأول.",
                granted = PermissionHelper.hasNotificationPermission(context),
                onGrant = onRequestNotifications
            )
            PermRow(
                title = "الميكروفون",
                desc = "للمحادثة الصوتية مع مساعد الذكاء الاصطناعي فقط عند الضغط على الزر.",
                granted = PermissionHelper.hasAudioPermission(context),
                onGrant = onRequestMic
            )
            OutlinedButton(
                onClick = onOpenBlockPreview,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("معاينة شاشة منع التطبيقات", color = FocusGreen, fontSize = 13.sp)
            }
        }

        // 2. Default Strictness & Essential Apps
        SettingsSectionCard("نظام الصرامة والتطبيقات المسموحة") {
            StrictnessLevel.entries.forEach { level ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.updateSettings { it.copy(defaultStrictness = level) } }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = settings.defaultStrictness == level,
                        onClick = { viewModel.updateSettings { it.copy(defaultStrictness = level) } },
                        colors = RadioButtonDefaults.colors(selectedColor = FocusGreen)
                    )
                    Text(level.titleAr, color = FocusTextLight, fontSize = 13.sp)
                }
            }
            ToggleRow(
                title = "تقييد الأقسام المشتتة داخل التطبيقات المدعومة",
                subtitle = "محاولة إرجاعك من YouTube Shorts أثناء المذاكرة (قد تتغير حسب تحديثات التطبيقات).",
                checked = settings.restrictDistractingSections,
                onChange = { v -> viewModel.updateSettings { it.copy(restrictDistractingSections = v) } }
            )
            Button(
                onClick = onOpenEssentialApps,
                colors = ButtonDefaults.buttonColors(containerColor = FocusBlue),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "إدارة التطبيقات المهمة المسموحة دائماً (${settings.essentialAllowedPackages.size})",
                    color = Color.White,
                    fontSize = 13.sp
                )
            }
        }

        // 3. AI & Voice Settings (Optional External API with Encrypted Key)
        SettingsSectionCard("إعدادات الصوت ومساعد الذكاء الاصطناعي") {
            ToggleRow(
                title = "قراءة ردود المساعد صوتياً تلقائياً",
                subtitle = "تحويل ردود المساعد الذكي إلى صوت عربي.",
                checked = settings.voiceAutoSpeak,
                onChange = { v -> viewModel.updateSettings { it.copy(voiceAutoSpeak = v) } }
            )
            ToggleRow(
                title = "تفعيل واجهة AI خارجية (اختياري)",
                subtitle = "يعمل المساعد محلياً بدون إنترنت؛ فعّل هذا الخيار فقط إذا أردت ربط مفتاح API خاص بك.",
                checked = settings.aiExternalConsent,
                onChange = { v -> viewModel.updateSettings { it.copy(aiExternalConsent = v) } }
            )
            if (settings.aiExternalConsent) {
                OutlinedTextField(
                    value = apiBaseUrl,
                    onValueChange = { apiBaseUrl = it },
                    label = { Text("رابط API (متوافق مع OpenAI Chat Completions)") },
                    placeholder = { Text("https://api.openai.com/v1") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = apiModel,
                    onValueChange = { apiModel = it },
                    label = { Text("اسم النموذج (Model)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = apiKeyInput,
                    onValueChange = { apiKeyInput = it },
                    label = { Text("مفتاح API (يُحفظ مشفراً على جهازك فقط)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        viewModel.repository.secureKeyStore.saveApiKey(apiKeyInput.trim())
                        viewModel.updateSettings {
                            it.copy(
                                aiApiBaseUrl = apiBaseUrl.trim(),
                                aiModel = apiModel.trim().ifBlank { "gpt-4o-mini" }
                            )
                        }
                        apiSavedMessage = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FocusGreen),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("حفظ إعدادات API المشفرة", color = Color.White)
                }
                if (apiSavedMessage) {
                    Text("تم الحفظ بأمان محلياً ✅", color = FocusGreen, fontSize = 12.sp)
                }
            }
        }

        // 4. Memory, Notifications & Theme Colors
        SettingsSectionCard("الذاكرة، الإشعارات، والألوان") {
            ToggleRow(
                title = "تفعيل ذاكرة الروتين اليومي",
                subtitle = "تذكيرك بمهامك المعتادة بداية كل يوم مع حرية التعديل.",
                checked = settings.memoryEnabled,
                onChange = { v -> viewModel.updateSettings { it.copy(memoryEnabled = v) } }
            )
            ToggleRow(
                title = "تفعيل الإشعارات والتنبيهات",
                subtitle = "تنبيهات المؤقت ونهاية المهام والمستوى الأول.",
                checked = settings.notificationsEnabled,
                onChange = { v -> viewModel.updateSettings { it.copy(notificationsEnabled = v) } }
            )
            OutlinedButton(
                onClick = onOpenRoutine,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("تعديل الروتين اليومي", color = FocusTextLight)
            }
            Text("نمط الألوان:", color = FocusTextLight, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val names = listOf("أزرق وأخضر", "كحلي وفيروزي", "ليلي وسماوي")
                names.forEachIndexed { idx, label ->
                    val selected = settings.colorThemeIndex == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) FocusGreen.copy(alpha = 0.2f) else FocusNavyBg)
                            .border(1.dp, if (selected) FocusGreen else FocusNavyBorder, RoundedCornerShape(10.dp))
                            .clickable { viewModel.updateSettings { it.copy(colorThemeIndex = idx) } }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(label, color = if (selected) FocusGreen else FocusTextMuted, fontSize = 11.sp)
                    }
                }
            }
        }

        // 5. Privacy & Data Control
        SettingsSectionCard("الخصوصية والبيانات") {
            Text(
                "• جميع مهامك وروتينك محفوظة محلياً على جهازك فقط.\n" +
                    "• لا يسجل FOCUS محاولات فتح التطبيقات ولا يعرض تقارير عقابية أو تأنيبية.\n" +
                    "• لا يتم إرسال أي نص لجهة خارجية إلا إذا فعّلت خيار API الخارجي بنفسك.",
                color = FocusTextMuted,
                fontSize = 12.sp,
                lineHeight = 19.sp
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { viewModel.clearRoutineMemory() },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("مسح الذاكرة", color = FocusAmber, fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = { showClearDataDialog = true },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("مسح كل البيانات", color = FocusDanger, fontSize = 12.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }

    if (showClearDataDialog) {
        AlertDialog(
            onDismissRequest = { showClearDataDialog = false },
            containerColor = FocusNavyCard,
            title = { Text("مسح جميع البيانات المحلية؟", color = FocusTextLight) },
            text = { Text("سيتم حذف المهام والمحادثات ومفتاح API المحفوظ محلياً.", color = FocusTextMuted) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.repository.clearAllUserData()
                        apiKeyInput = ""
                        showClearDataDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FocusDanger)
                ) {
                    Text("نعم، امسح", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDataDialog = false }) {
                    Text("إلغاء", color = FocusTextMuted)
                }
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(FocusNavyCard)
            .border(1.dp, FocusNavyBorder, RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(title, color = FocusTextLight, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        content()
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = FocusTextLight, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = FocusTextMuted, fontSize = 11.sp, lineHeight = 16.sp)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = FocusGreen)
        )
    }
}

@Composable
private fun PermRow(
    title: String,
    desc: String,
    granted: Boolean,
    onGrant: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(FocusNavyBg.copy(alpha = 0.65f))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = FocusTextLight, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(desc, color = FocusTextMuted, fontSize = 11.sp, lineHeight = 15.sp)
        }
        Spacer(modifier = Modifier.width(8.dp))
        if (granted) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = "مفعّل", tint = FocusGreen)
        } else {
            OutlinedButton(onClick = onGrant, shape = RoundedCornerShape(10.dp)) {
                Text("تفعيل", color = FocusGreen, fontSize = 12.sp)
            }
        }
    }
}
