package com.focus.timemanager.focus

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.focus.timemanager.FocusApp
import com.focus.timemanager.MainActivity
import com.focus.timemanager.R
import com.focus.timemanager.data.StrictnessLevel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale

class FocusForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var timerJob: Job? = null
    private var lastAlertTimeMs: Long = 0L
    private var lastNotifiedFinished: Boolean = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(NOTIF_ID_RUNNING, buildStatusNotification())
        startLoopIfNeeded()
        return START_STICKY
    }

    private fun startLoopIfNeeded() {
        if (timerJob?.isActive == true) return
        timerJob = serviceScope.launch {
            var tickCount = 0
            while (isActive) {
                delay(1000L)
                FocusSessionManager.onTickSecond()
                val st = FocusSessionManager.state.value

                updateRunningNotification()

                if ((st.isTimeUp || st.breakFinished) && !lastNotifiedFinished) {
                    lastNotifiedFinished = true
                    sendCompletionNotification(
                        title = if (st.isTimeUp) "انتهى وقت المهمة" else "انتهت فترة الراحة",
                        body = if (st.isTimeUp) {
                            "اختر خطوتك التالية لمهمة: ${st.activeTaskTitle}"
                        } else {
                            "يمكنك العودة وبدء المهمة التالية عندما تكون مستعداً."
                        }
                    )
                } else if (!st.isTimeUp && !st.breakFinished) {
                    lastNotifiedFinished = false
                }

                // Fallback UsageStats check every 2 seconds if AccessibilityService is not enabled
                tickCount++
                if (tickCount % 2 == 0 && st.isRunning && !st.isOnBreak && !st.isTimeUp) {
                    if (!PermissionHelper.isAccessibilityEnabled(this@FocusForegroundService) &&
                        PermissionHelper.hasUsageStatsPermission(this@FocusForegroundService)
                    ) {
                        checkForegroundAppViaUsageStats(st.strictnessLevel)
                    }
                }

                if (!st.isRunning && !st.isOnBreak && !st.isTimeUp && !st.breakFinished) {
                    stopSelf()
                    break
                }
            }
        }
    }

    private fun checkForegroundAppViaUsageStats(level: StrictnessLevel) {
        val pkg = queryTopPackage() ?: return
        if (FocusSessionManager.isPackageAllowedNow(pkg)) return

        val now = System.currentTimeMillis()
        if (now - lastAlertTimeMs < 3500L) return
        lastAlertTimeMs = now

        when (level) {
            StrictnessLevel.LEVEL_1_ALERT -> {
                sendReminderAlertNotification()
            }
            StrictnessLevel.LEVEL_2_BLOCK, StrictnessLevel.LEVEL_3_MAX -> {
                val blockIntent = Intent(this, BlockOverlayActivity::class.java).apply {
                    addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP or
                            Intent.FLAG_ACTIVITY_CLEAR_TOP
                    )
                }
                runCatching { startActivity(blockIntent) }
            }
        }
    }

    private fun queryTopPackage(): String? {
        val usm = getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return null
        val end = System.currentTimeMillis()
        val begin = end - 10_000L
        val events = usm.queryEvents(begin, end)
        val event = UsageEvents.Event()
        var lastPkg: String? = null
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED ||
                event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
            ) {
                lastPkg = event.packageName
            }
        }
        return lastPkg
    }

    private fun buildStatusNotification(): Notification {
        val st = FocusSessionManager.state.value
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pi = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = when {
            st.isOnBreak -> "فترة راحة — FOCUS"
            st.isRunning -> "وضع التركيز نشط: ${st.activeTaskTitle}"
            st.isTimeUp -> "انتهى وقت المهمة — بانتظار قرارك"
            else -> "FOCUS جاهز"
        }

        val sec = if (st.isOnBreak) st.breakRemainingSeconds else st.remainingSeconds
        val timeText = formatSeconds(sec)
        val body = when {
            st.isOnBreak -> "الوقت المتبقي للراحة: $timeText"
            st.isRunning -> "المتبقي: $timeText • ${st.strictnessLevel.titleAr}"
            else -> "اضغط للعودة إلى التطبيق"
        }

        return NotificationCompat.Builder(this, CHANNEL_STATUS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(pi)
            .setOngoing(st.isRunning || st.isOnBreak)
            .setSilent(true)
            .build()
    }

    private fun updateRunningNotification() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        nm.notify(NOTIF_ID_RUNNING, buildStatusNotification())
    }

    private fun sendReminderAlertNotification() {
        if (!FocusApp.instance.repository.data.value.settings.notificationsEnabled) return
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pi = PendingIntent.getActivity(
            this,
            1,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(this, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("عد إلى مهمتك!")
            .setContentText("أنت الآن في وقت التركيز. لا تجعل التطبيقات تسرق وقتك.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        nm.notify(NOTIF_ID_ALERT, notif)
    }

    private fun sendCompletionNotification(title: String, body: String) {
        if (!FocusApp.instance.repository.data.value.settings.notificationsEnabled) return
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pi = PendingIntent.getActivity(
            this,
            2,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(this, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        nm.notify(NOTIF_ID_COMPLETE, notif)
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val statusChannel = NotificationChannel(
                CHANNEL_STATUS,
                "مؤقت جلسة التركيز",
                NotificationManager.IMPORTANCE_LOW
            )
            val alertChannel = NotificationChannel(
                CHANNEL_ALERTS,
                "تنبيهات التركيز والانتهاء",
                NotificationManager.IMPORTANCE_HIGH
            )
            nm.createNotificationChannel(statusChannel)
            nm.createNotificationChannel(alertChannel)
        }
    }

    override fun onDestroy() {
        timerJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_STATUS = "focus_status_channel"
        const val CHANNEL_ALERTS = "focus_alerts_channel"
        const val NOTIF_ID_RUNNING = 1001
        const val NOTIF_ID_ALERT = 1002
        const val NOTIF_ID_COMPLETE = 1003

        fun formatSeconds(seconds: Int): String {
            val clamped = seconds.coerceAtLeast(0)
            val h = clamped / 3600
            val m = (clamped % 3600) / 60
            val s = clamped % 60
            return if (h > 0) {
                String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
            } else {
                String.format(Locale.US, "%02d:%02d", m, s)
            }
        }
    }
}
