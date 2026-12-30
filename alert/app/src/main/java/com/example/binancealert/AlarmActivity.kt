package com.example.binancealert

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioAttributes
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class AlarmActivity : AppCompatActivity() {

    private var vibrator: Vibrator? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private val handler = Handler(Looper.getMainLooper())
    private var isStopped = false
    private var remainingSeconds = DURATION_SECONDS

    private lateinit var titleView: TextView
    private lateinit var textView: TextView
    private lateinit var countdownView: TextView

    private val stopRunnable = Runnable { stopAndClose() }

    private val tickRunnable = object : Runnable {
        override fun run() {
            if (isStopped) return
            remainingSeconds -= 1
            if (remainingSeconds <= 0) {
                stopAndClose()
                return
            }
            countdownView.text = "باقي $remainingSeconds ثانية"
            handler.postDelayed(this, 1_000L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // باش تشعل الشاشة وتبقى خدامة حتى إلى كان التليفون مبلوكي
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }

        buildUi()
        applyIntentAndStart(intent)
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        if (intent != null) {
            setIntent(intent)
            applyIntentAndStart(intent)
        }
    }

    private fun buildUi() {
        val density = resources.displayMetrics.density
        fun dp(value: Int): Int = (value * density).toInt()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#121418"))
            setPadding(dp(28), dp(48), dp(28), dp(48))
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }

        val badge = TextView(this).apply {
            text = "تنبيه سعر BINANCE"
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#121418"))
            gravity = Gravity.CENTER
            setPadding(dp(18), dp(8), dp(18), dp(8))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#F0B90B"))
                cornerRadius = dp(24).toFloat()
            }
        }

        titleView = TextView(this).apply {
            textSize = 28f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(0, dp(28), 0, dp(12))
        }

        textView = TextView(this).apply {
            textSize = 20f
            setTextColor(Color.parseColor("#D9DEE8"))
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(28))
        }

        countdownView = TextView(this).apply {
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#F0B90B"))
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(20))
        }

        val hintView = TextView(this).apply {
            text = "اضغط على Volume Up أو Volume Down باش توقف الفيبريشن ديريكت"
            textSize = 16f
            setTextColor(Color.parseColor("#9AA3B2"))
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(36))
        }

        val stopButton = Button(this).apply {
            text = "إيقاف الفيبريشن"
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            isAllCaps = false
            setPadding(dp(32), dp(16), dp(32), dp(16))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#E03A4E"))
                cornerRadius = dp(14).toFloat()
            }
            setOnClickListener { stopAndClose() }
        }

        root.addView(badge)
        root.addView(titleView)
        root.addView(textView)
        root.addView(countdownView)
        root.addView(hintView)
        root.addView(
            stopButton,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )

        setContentView(root)
    }

    private fun applyIntentAndStart(currentIntent: Intent) {
        isStopped = false
        val title = currentIntent.getStringExtra(BinanceNotificationListener.EXTRA_ALERT_TITLE)
            ?.ifBlank { "Binance Alert!" } ?: "Binance Alert!"
        val text = currentIntent.getStringExtra(BinanceNotificationListener.EXTRA_ALERT_TEXT).orEmpty()

        titleView.text = title
        textView.text = text.ifBlank { "وصل السعر للهدف!" }

        remainingSeconds = DURATION_SECONDS
        countdownView.text = "باقي $remainingSeconds ثانية"

        handler.removeCallbacks(stopRunnable)
        handler.removeCallbacks(tickRunnable)
        acquireWakeLock()
        startVibrationForOneMinute()
        handler.postDelayed(stopRunnable, DURATION_MS)
        handler.postDelayed(tickRunnable, 1_000L)
    }

    private fun acquireWakeLock() {
        try {
            if (wakeLock?.isHeld == true) return
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = pm.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "BinanceAlertVibrator::AlarmWakeLock"
            ).apply {
                setReferenceCounted(false)
                acquire(DURATION_MS + 5_000L)
            }
        } catch (_: Exception) {
            // لا يوجد ضرر إلا فشل الـ WakeLock
        }
    }

    private fun releaseWakeLock() {
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        } catch (_: Exception) {
            // ignore
        } finally {
            wakeLock = null
        }
    }

    private fun startVibrationForOneMinute() {
        val currentVibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        vibrator = currentVibrator

        if (!currentVibrator.hasVibrator()) return
        currentVibrator.cancel()

        // نمط: يوقف 0ms، يفيبري 1000ms (ثانية)، يوقف 400ms، ويعاود
        val pattern = longArrayOf(0, 1000, 400)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val effect = VibrationEffect.createWaveform(pattern, 0)
            val attrs = VibrationAttributes.Builder()
                .setUsage(VibrationAttributes.USAGE_ALARM)
                .build()
            currentVibrator.vibrate(effect, attrs)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val effect = VibrationEffect.createWaveform(pattern, 0)
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            @Suppress("DEPRECATION")
            currentVibrator.vibrate(effect, attrs)
        } else {
            @Suppress("DEPRECATION")
            currentVibrator.vibrate(pattern, 0)
        }
    }

    // هنا فين كنسمعو لزر Volume Up و Volume Down باش يوقف الفيبريشن ديريكت
    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
            stopAndClose()
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    private fun stopAlarmResources() {
        handler.removeCallbacks(stopRunnable)
        handler.removeCallbacks(tickRunnable)
        vibrator?.cancel()
        releaseWakeLock()

        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(BinanceNotificationListener.ALERT_NOTIFICATION_ID)
    }

    private fun stopAndClose() {
        if (isStopped) return
        isStopped = true
        stopAlarmResources()
        finish()
    }

    override fun onDestroy() {
        isStopped = true
        stopAlarmResources()
        super.onDestroy()
    }

    companion object {
        private const val DURATION_SECONDS = 60
        private const val DURATION_MS = 60_000L
    }
}
