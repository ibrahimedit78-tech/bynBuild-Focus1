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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focus.timemanager.data.StrictnessLevel
import com.focus.timemanager.focus.PermissionHelper
import com.focus.timemanager.ui.FocusViewModel
import com.focus.timemanager.ui.theme.FocusBlue
import com.focus.timemanager.ui.theme.FocusGreen
import com.focus.timemanager.ui.theme.FocusNavyBg
import com.focus.timemanager.ui.theme.FocusNavyBorder
import com.focus.timemanager.ui.theme.FocusNavyCard
import com.focus.timemanager.ui.theme.FocusTextLight
import com.focus.timemanager.ui.theme.FocusTextMuted

@Composable
fun WelcomeScreen(onContinue: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(FocusNavyBg, Color(0xFF0E1B34), FocusNavyBg))
            )
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(modifier = Modifier.height(24.dp))

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(CircleShape)
                    .background(FocusGreen.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = FocusGreen,
                    modifier = Modifier.size(50.dp)
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = "FOCUS",
                fontSize = 34.sp,
                fontWeight = FontWeight.ExtraBold,
                color = FocusTextLight,
                letterSpacing = 2.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "مدير وقتك الشخصي الذكي",
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                color = FocusGreen
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "ينظم يومك معك بالعربية، يحفظ روتينك، ويحميك من المشتتات أثناء التركيز — دون عقوبات أو قرارات مفروضة عليك.",
                fontSize = 15.sp,
                color = FocusTextMuted,
                textAlign = TextAlign.Center,
                lineHeight = 23.sp
            )
        }

        Spacer(modifier = Modifier.height(28.dp))

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            WelcomeFeatureRow(
                icon = Icons.Rounded.AutoAwesome,
                title = "مساعد ذكي بالكتابة والصوت",
                desc = "أخبره بمهامك بالعربية فيرتب يومك مع مراعاة أوقات الصلاة والراحة، ولا يعتمد أي تعديل إلا بموافقتك."
            )
            WelcomeFeatureRow(
                icon = Icons.Rounded.Shield,
                title = "نظام صرامة حقيقي بـ 3 مستويات",
                desc = "يبدأ يدوياً بضغطتك، يسمح بتطبيق مهمتك والتطبيقات الضرورية، ويعرض شاشة العودة عند محاولة التشتت."
            )
            WelcomeFeatureRow(
                icon = Icons.Rounded.Schedule,
                title = "أنت صاحب القرار دائماً",
                desc = "تحدد مدة كل مهمة ومدة راحتك بنفسك، وتقرر عند انتهاء الوقت: إكمال، تمديد، أو نقل."
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        Button(
            onClick = onContinue,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            Text(
                text = "ابدأ الإعداد الآن",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }
}

@Composable
private fun WelcomeFeatureRow(icon: ImageVector, title: String, desc: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(FocusNavyCard)
            .border(1.dp, FocusNavyBorder, RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(FocusBlue.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = FocusGreen, modifier = Modifier.size(24.dp))
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column {
            Text(title, color = FocusTextLight, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Text(desc, color = FocusTextMuted, fontSize = 13.sp, lineHeight = 20.sp)
        }
    }
}

@Composable
fun SetupScreen(
    viewModel: FocusViewModel,
    onRequestNotifications: () -> Unit,
    onRequestMic: () -> Unit,
    onFinish: () -> Unit
) {
    val context = LocalContext.current
    val data by viewModel.appData.collectAsState()
    var name by remember { mutableStateOf(data.settings.userName) }
    var selectedStrictness by remember { mutableStateOf(data.settings.defaultStrictness) }
    var selectedRoutineIds by remember(data.routines) {
        mutableStateOf(data.routines.filter { it.isEnabled }.map { it.id }.toSet())
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Text(
            text = "الإعداد الأولي",
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = FocusTextLight
        )
        Text(
            text = "خصص تجربتك في دقيقة واحدة (يمكنك تعديل كل شيء لاحقاً من الإعدادات).",
            fontSize = 14.sp,
            color = FocusTextMuted
        )

        // 1. User Name
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(FocusNavyCard)
                .padding(16.dp)
        ) {
            Text("ما اسمك؟", color = FocusTextLight, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                placeholder = { Text("مثال: عبدالله", color = FocusTextMuted) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // 2. Default Strictness
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(FocusNavyCard)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "مستوى الصرامة الافتراضي",
                color = FocusTextLight,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp
            )
            StrictnessLevel.entries.forEach { level ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { selectedStrictness = level }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = selectedStrictness == level,
                        onClick = { selectedStrictness = level },
                        colors = RadioButtonDefaults.colors(selectedColor = FocusGreen)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Text(level.titleAr, color = FocusTextLight, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                        Text(level.descriptionAr, color = FocusTextMuted, fontSize = 12.sp)
                    }
                }
            }
        }

        // 3. Daily Routine selection
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(FocusNavyCard)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                "مهام روتينك اليومي المعتادة",
                color = FocusTextLight,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp
            )
            Text(
                "اختر ما تريد تذكره يومياً (ولن تُضاف إلا بموافقتك):",
                color = FocusTextMuted,
                fontSize = 12.sp
            )
            data.routines.forEach { item ->
                val checked = item.id in selectedRoutineIds
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            selectedRoutineIds = if (checked) selectedRoutineIds - item.id else selectedRoutineIds + item.id
                        }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = checked,
                        onCheckedChange = {
                            selectedRoutineIds = if (it) selectedRoutineIds + item.id else selectedRoutineIds - item.id
                        },
                        colors = CheckboxDefaults.colors(checkedColor = FocusGreen)
                    )
                    Text(
                        "${item.title} (${item.defaultDurationMinutes} دقيقة)",
                        color = FocusTextLight,
                        fontSize = 14.sp
                    )
                }
            }
        }

        // 4. Permissions explanation
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(FocusNavyCard)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                "صلاحيات نظام التركيز (اختيارية الآن ويمكن تفعيلها لاحقاً)",
                color = FocusTextLight,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp
            )
            PermissionSetupRow(
                title = "إمكانية الوصول (Accessibility)",
                reason = "لاكتشاف فتح التطبيقات غير المسموحة فوراً أثناء جلسة التركيز فقط.",
                granted = PermissionHelper.isAccessibilityEnabled(context),
                onAction = { PermissionHelper.openAccessibilitySettings(context) }
            )
            PermissionSetupRow(
                title = "الوصول لبيانات الاستخدام (Usage Access)",
                reason = "للتأكد من التطبيق المفتوح حالياً كدعم إضافي لنظام التركيز.",
                granted = PermissionHelper.hasUsageStatsPermission(context),
                onAction = { PermissionHelper.openUsageAccessSettings(context) }
            )
            PermissionSetupRow(
                title = "العرض فوق التطبيقات (Overlay)",
                reason = "لعرض شاشة «عد إلى مهمتك!» بوضوح فوق التطبيقات غير المسموحة.",
                granted = PermissionHelper.hasOverlayPermission(context),
                onAction = { PermissionHelper.openOverlaySettings(context) }
            )
            PermissionSetupRow(
                title = "الإشعارات والميكروفون",
                reason = "لتنبيهات انتهاء المؤقت وللمحادثة الصوتية مع المساعد الذكي.",
                granted = PermissionHelper.hasNotificationPermission(context) && PermissionHelper.hasAudioPermission(context),
                onAction = {
                    onRequestNotifications()
                    onRequestMic()
                }
            )
        }

        Button(
            onClick = {
                viewModel.completeOnboarding(name, selectedStrictness, selectedRoutineIds)
                onFinish()
            },
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
        ) {
            Text("حفظ والدخول إلى FOCUS", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun PermissionSetupRow(
    title: String,
    reason: String,
    granted: Boolean,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(FocusNavyBg.copy(alpha = 0.6f))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = FocusTextLight, fontWeight = FontWeight.Medium, fontSize = 13.sp)
            Text(reason, color = FocusTextMuted, fontSize = 11.sp, lineHeight = 16.sp)
        }
        Spacer(modifier = Modifier.width(8.dp))
        if (granted) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = FocusGreen)
        } else {
            OutlinedButton(onClick = onAction, shape = RoundedCornerShape(10.dp)) {
                Text("تفعيل", color = FocusGreen, fontSize = 12.sp)
            }
        }
    }
}
