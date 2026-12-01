package com.focus.timemanager.focus

import android.accessibilityservice.AccessibilityService
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import androidx.core.app.NotificationCompat
import com.focus.timemanager.FocusApp
import com.focus.timemanager.MainActivity
import com.focus.timemanager.R
import com.focus.timemanager.data.StrictnessLevel

class FocusAccessibilityService : AccessibilityService() {

    private var lastActionTimeMs: Long = 0L

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val session = FocusSessionManager.state.value
        if (!session.isRunning || session.isOnBreak || session.isTimeUp) return

        val pkg = event.packageName?.toString() ?: return

        // 1. Check if the package itself is allowed
        if (!FocusSessionManager.isPackageAllowedNow(pkg)) {
            handleDisallowedPackage(session.strictnessLevel)
            return
        }

        // 2. Best-effort in-app distraction guard when allowed task app is YouTube / social
        //    (e.g., YouTube Shorts player/shelf while studying or reading an English story)
        val restrictInApp = FocusApp.instance.repository.data.value.settings.restrictDistractingSections
        if (restrictInApp &&
            pkg in session.assignedPackages &&
            session.strictnessLevel != StrictnessLevel.LEVEL_1_ALERT &&
            event.eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED
        ) {
            if (pkg == "com.google.android.youtube") {
                val root = rootInActiveWindow ?: return
                if (containsYouTubeShortsPlayer(root)) {
                    val now = System.currentTimeMillis()
                    if (now - lastActionTimeMs > 2500L) {
                        lastActionTimeMs = now
                        performGlobalAction(GLOBAL_ACTION_BACK)
                        sendGentleAlert(
                            "عد إلى مهمتك!",
                            "تم إرجاعك من المقاطع القصيرة (Shorts) للحفاظ على تركيزك في المهمة."
                        )
                    }
                }
            }
        }
    }

    private fun handleDisallowedPackage(level: StrictnessLevel) {
        val now = System.currentTimeMillis()
        if (now - lastActionTimeMs < 1800L) return
        lastActionTimeMs = now

        when (level) {
            StrictnessLevel.LEVEL_1_ALERT -> {
                sendGentleAlert(
                    "عد إلى مهمتك!",
                    "أنت الآن في وقت التركيز. لا تجعل التطبيقات تسرق وقتك."
                )
            }
            StrictnessLevel.LEVEL_2_BLOCK -> {
                launchBlockScreen()
            }
            StrictnessLevel.LEVEL_3_MAX -> {
                performGlobalAction(GLOBAL_ACTION_HOME)
                launchBlockScreen()
            }
        }
    }

    private fun launchBlockScreen() {
        val intent = Intent(this, BlockOverlayActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
            )
        }
        runCatching { startActivity(intent) }
    }

    private fun sendGentleAlert(title: String, body: String) {
        if (!FocusApp.instance.repository.data.value.settings.notificationsEnabled) return
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pi = PendingIntent.getActivity(
            this,
            10,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(this, FocusForegroundService.CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        nm.notify(FocusForegroundService.NOTIF_ID_ALERT, notif)
    }

    private fun containsYouTubeShortsPlayer(root: AccessibilityNodeInfo): Boolean {
        val knownShortsIds = listOf(
            "com.google.android.youtube:id/reel_player_page_container",
            "com.google.android.youtube:id/reel_watch_player"
        )
        for (id in knownShortsIds) {
            val found = runCatching { root.findAccessibilityNodeInfosByViewId(id) }.getOrNull()
            if (!found.isNullOrEmpty()) return true
        }
        return false
    }

    override fun onInterrupt() {
        // No violation logging by design
    }
}
