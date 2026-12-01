package com.focus.timemanager

import android.app.Application
import android.content.Intent
import com.focus.timemanager.data.FocusRepository
import com.focus.timemanager.focus.FocusSessionManager
import kotlin.system.exitProcess

class FocusApp : Application() {
    lateinit var repository: FocusRepository
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this

        Thread.setDefaultUncaughtExceptionHandler { _, throwable ->
            runCatching {
                val intent = Intent(applicationContext, CrashReportActivity::class.java).apply {
                    addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TASK
                    )
                    putExtra(CrashReportActivity.EXTRA_ERROR, throwable.stackTraceToString())
                }
                applicationContext.startActivity(intent)
            }
            android.os.Process.killProcess(android.os.Process.myPid())
            exitProcess(1)
        }

        repository = FocusRepository(applicationContext)
        FocusSessionManager.init(applicationContext, repository)
    }

    companion object {
        @Volatile
        lateinit var instance: FocusApp
            private set
    }
}
