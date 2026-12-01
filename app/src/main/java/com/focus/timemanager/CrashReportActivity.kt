package com.focus.timemanager

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class CrashReportActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val errorText = intent.getStringExtra(EXTRA_ERROR) ?: "لا توجد تفاصيل للخطأ"

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0B1221"))
            setPadding(40, 80, 40, 40)
        }

        val title = TextView(this).apply {
            text = "حدث خطأ غير متوقع في FOCUS"
            setTextColor(Color.parseColor("#10B981"))
            textSize = 20f
        }

        val subtitle = TextView(this).apply {
            text = "اضغط على «نسخ تفاصيل الخطأ» وأرسله لي وسأصلحه فوراً:"
            setTextColor(Color.parseColor("#94A3B8"))
            textSize = 14f
            setPadding(0, 16, 0, 24)
        }

        val copyBtn = Button(this).apply {
            text = "نسخ تفاصيل الخطأ"
            setBackgroundColor(Color.parseColor("#10B981"))
            setTextColor(Color.WHITE)
            setOnClickListener {
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("FOCUS Crash", errorText))
                Toast.makeText(this@CrashReportActivity, "تم نسخ الخطأ", Toast.LENGTH_SHORT).show()
            }
        }

        val scroll = ScrollView(this).apply {
            setPadding(0, 24, 0, 0)
        }

        val logView = TextView(this).apply {
            text = errorText
            setTextColor(Color.parseColor("#F8FAFC"))
            textSize = 11f
            setTextIsSelectable(true)
        }

        scroll.addView(logView)
        root.addView(title)
        root.addView(subtitle)
        root.addView(copyBtn)
        root.addView(scroll)

        setContentView(root)
    }

    companion object {
        const val EXTRA_ERROR = "extra_error"
    }
}
