package com.example.binancealert

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private lateinit var statusView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        buildUi()
        requestPostNotificationsIfNeeded()
    }

    override fun onResume() {
        super.onResume()
        updatePermissionStatus()
    }

    private fun buildUi() {
        val density = resources.displayMetrics.density
        fun dp(value: Int): Int = (value * density).toInt()

        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#F5F6F8"))
            isFillViewport = true
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(48), dp(24), dp(32))
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }

        val headerTitle = TextView(this).apply {
            text = "Binance Alert Vibrator"
            textSize = 26f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#181A20"))
            gravity = Gravity.CENTER
        }

        val headerSub = TextView(this).apply {
            text = "كيراقب إشعارات Binance ويفيبري لمدة دقيقة كاملة حتى تضغط على Volume Up أو Volume Down."
            textSize = 15f
            setTextColor(Color.parseColor("#5C6470"))
            gravity = Gravity.CENTER
            setPadding(0, dp(10), 0, dp(24))
        }

        statusView = TextView(this).apply {
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(16), dp(14), dp(16), dp(14))
        }

        val spacerSmall = { heightDp: Int ->
            View(this).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    dp(heightDp)
                )
            }
        }

        val makeButton = { label: String, bgHex: String, textHex: String, action: () -> Unit ->
            Button(this).apply {
                text = label
                textSize = 16f
                typeface = Typeface.DEFAULT_BOLD
                isAllCaps = false
                setTextColor(Color.parseColor(textHex))
                setPadding(dp(18), dp(16), dp(18), dp(16))
                background = GradientDrawable().apply {
                    setColor(Color.parseColor(bgHex))
                    cornerRadius = dp(12).toFloat()
                }
                setOnClickListener { action() }
            }
        }

        val btnGrant = makeButton(
            "1. تفعيل صلاحية قراءة إشعارات Binance",
            "#F0B90B",
            "#181A20"
        ) {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }

        val btnTest = makeButton(
            "2. تجربة الفيبريشن دابا",
            "#181A20",
            "#FFFFFF"
        ) {
            val intent = Intent(this@MainActivity, AlarmActivity::class.java).apply {
                putExtra(BinanceNotificationListener.EXTRA_ALERT_TITLE, "تجربة: BTC/USDT")
                putExtra(BinanceNotificationListener.EXTRA_ALERT_TEXT, "وصل السعر للهدف!")
            }
            startActivity(intent)
        }

        val btnBattery = makeButton(
            "3. إعدادات البطارية (Unrestricted)",
            "#FFFFFF",
            "#181A20"
        ) {
            openBatterySettings()
        }

        val tipView = TextView(this).apply {
            text = "ملاحظة: باش ما يطفيش الأندرويد التطبيق فـ الخلفية، دخل لإعدادات البطارية ودير ليه Unrestricted."
            textSize = 14f
            setTextColor(Color.parseColor("#6B7280"))
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(22), dp(8), 0)
        }

        root.addView(headerTitle)
        root.addView(headerSub)
        root.addView(statusView)
        root.addView(spacerSmall(24))
        root.addView(btnGrant)
        root.addView(spacerSmall(14))
        root.addView(btnTest)
        root.addView(spacerSmall(14))
        root.addView(btnBattery)
        root.addView(tipView)

        scroll.addView(root)
        setContentView(scroll)
    }

    private fun updatePermissionStatus() {
        val enabled = isNotificationListenerEnabled()
        val density = resources.displayMetrics.density
        val radius = 12f * density
        if (enabled) {
            statusView.text = "حالة الصلاحية: مفعّلة وخدّامة"
            statusView.setTextColor(Color.parseColor("#0F5132"))
            statusView.background = GradientDrawable().apply {
                setColor(Color.parseColor("#D1E7DD"))
                cornerRadius = radius
            }
        } else {
            statusView.text = "حالة الصلاحية: مازال ما مفعّلاش — ضغط على الزر 1"
            statusView.setTextColor(Color.parseColor("#842029"))
            statusView.background = GradientDrawable().apply {
                setColor(Color.parseColor("#F8D7DA"))
                cornerRadius = radius
            }
        }
    }

    private fun isNotificationListenerEnabled(): Boolean {
        val flat = Settings.Secure.getString(contentResolver, "enabled_notification_listeners")
            ?: return false
        if (flat.isBlank()) return false
        return flat.split(":").any { entry ->
            ComponentName.unflattenFromString(entry)?.packageName == packageName
        }
    }

    private fun openBatterySettings() {
        try {
            startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        } catch (_: Exception) {
            val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
            }
            startActivity(fallback)
        }
    }

    private fun requestPostNotificationsIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    REQ_POST_NOTIFICATIONS
                )
            }
        }
    }

    companion object {
        private const val REQ_POST_NOTIFICATIONS = 100
    }
}
