package com.example.binancealert

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat

class BinanceNotificationListener : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn == null) return

        // كنتأكدو أن الإشعار جاي غير من تطبيق Binance
        if (sbn.packageName != BINANCE_PACKAGE) return

        // نتجاهلو الإشعارات المجمّعة (group summary) باش ما يتعاودش الإنذار جوج مرات
        val notification = sbn.notification ?: return
        if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

        val extras = notification.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()
        val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString().orEmpty()
        val displayText = if (bigText.isNotBlank()) bigText else text
        val fullText = "$title $text $bigText $subText".lowercase()

        // كلمات مفتاحية باش نعرفو باللي راه Alert ديال السعر ماشي إعلان
        val isPriceAlert = PRICE_ALERT_KEYWORDS.any { fullText.contains(it) }
        if (!isPriceAlert) return

        // منع التكرار السريع لنفس الإشعار إلا غير دار ليه تحديث فـ أقل من 3 ثواني
        val now = SystemClock.elapsedRealtime()
        val signature = "${sbn.key}|$title|$displayText"
        if (signature == lastSignature && (now - lastTriggerTimeMs) < DUPLICATE_WINDOW_MS) {
            return
        }
        lastSignature = signature
        lastTriggerTimeMs = now

        triggerAlarm(
            title = title.ifBlank { "Binance Alert!" },
            text = displayText
        )
    }

    private fun triggerAlarm(title: String, text: String) {
        val alarmIntent = Intent(this, AlarmActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
            putExtra(EXTRA_ALERT_TITLE, title)
            putExtra(EXTRA_ALERT_TEXT, text)
        }

        // نطلقو إشعار بـ Full-Screen Intent كضمانة إضافية إلا كان التليفون مبلوكي (خصوصاً Android 14+)
        postFullScreenNotification(title, text, alarmIntent)

        // ونحلو شاشة الإنذار ديريكت
        try {
            startActivity(alarmIntent)
        } catch (_: Exception) {
            // إلا منع النظام الفتح المباشر، إشعار الـ Full-Screen غادي يتكلف
        }
    }

    private fun postFullScreenNotification(title: String, text: String, alarmIntent: Intent) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val existing = nm.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "تنبيهات أسعار Binance",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "قناة مخصصة لإيقاظ الشاشة وتشغيل الفيبريشن ملي يوصل تنبيه سعر من Binance"
                    setSound(null, null)
                    enableVibration(false)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                }
                nm.createNotificationChannel(channel)
            }
        }

        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val pendingIntent = PendingIntent.getActivity(this, 0, alarmIntent, flags)

        val alertNotification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(text.ifBlank { "وصل السعر للهدف!" })
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setSilent(true)
            .setContentIntent(pendingIntent)
            .setFullScreenIntent(pendingIntent, true)
            .build()

        try {
            nm.notify(ALERT_NOTIFICATION_ID, alertNotification)
        } catch (_: SecurityException) {
            // صلاحية الإشعارات مازال ما معطياش، الفتح المباشر للـ Activity خدام
        }
    }

    companion object {
        const val BINANCE_PACKAGE = "com.binance.dev"
        const val CHANNEL_ID = "binance_price_alert_channel"
        const val ALERT_NOTIFICATION_ID = 9001
        const val EXTRA_ALERT_TITLE = "ALERT_TITLE"
        const val EXTRA_ALERT_TEXT = "ALERT_TEXT"

        private const val DUPLICATE_WINDOW_MS = 3_000L

        private val PRICE_ALERT_KEYWORDS = listOf(
            "alert",
            "price",
            "reached",
            "crossed",
            "above",
            "below",
            "rose",
            "fell",
            "تنبيه",
            "سعر"
        )

        @Volatile
        private var lastSignature: String = ""

        @Volatile
        private var lastTriggerTimeMs: Long = 0L
    }
}
