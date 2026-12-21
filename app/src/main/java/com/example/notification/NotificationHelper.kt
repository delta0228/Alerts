package com.example.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.factcheck.FilteredFactCheckAlert
import com.example.model.AlertHistory

class NotificationHelper(private val context: Context) {

    companion object {
        const val CHANNEL_ID = "stock_alerts_channel"
        const val CHANNEL_NAME = "주식 조건 알림 (Stock Alert)"
        const val CHANNEL_DESC = "사용자가 설정한 기술적 지표 및 가격 도달 알림"
        const val FACT_CHECK_CHANNEL_ID = "fact_check_alerts_channel"
        const val FACT_CHECK_CHANNEL_NAME = "팩트체크 요약 알림 (Fact-Check Alert)"
        const val FACT_CHECK_CHANNEL_DESC = "공신력 출처(Tier 1/복수 Tier 2)로 검증된 핵심 사실 요약 알림"
        const val EXTRA_SYMBOL = "EXTRA_SYMBOL"

        fun extractDeepLinkSymbol(intent: Intent?): String? {
            return intent?.getStringExtra(EXTRA_SYMBOL)?.trim()?.takeIf { it.isNotEmpty() }
        }
    }

    init {
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(CHANNEL_ID, CHANNEL_NAME, importance).apply {
                description = CHANNEL_DESC
                enableVibration(true)
                setShowBadge(true)
            }
            val notificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)

            val factCheckChannel = NotificationChannel(
                FACT_CHECK_CHANNEL_ID,
                FACT_CHECK_CHANNEL_NAME,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = FACT_CHECK_CHANNEL_DESC
                enableVibration(false)
                setShowBadge(true)
            }
            notificationManager.createNotificationChannel(factCheckChannel)
        }
    }

    fun sendStockAlertNotification(alert: AlertHistory) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_SYMBOL, alert.symbol)
        }
        val requestCode = (alert.id.takeIf { it != 0L } ?: alert.symbol.hashCode().toLong()).toInt()
        val pendingIntent = PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val isKorean = alert.symbol.all { it.isDigit() }
        val priceStr = if (isKorean) "%,.0f원".format(alert.triggeredPrice) else "$%,.2f".format(alert.triggeredPrice)
        val rateStr = "%+,.2f%%".format(alert.changeRate)
        val title = "[${alert.stockName}] ${alert.ruleName}"
        val content = "$priceStr ($rateStr) · ${alert.message}"

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(title)
            .setContentText(content)
            .setStyle(NotificationCompat.BigTextStyle().bigText(content))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        try {
            val notificationManager = NotificationManagerCompat.from(context)
            notificationManager.notify(requestCode, builder.build())
        } catch (_: SecurityException) {
            // Permission not granted on Android 13+ yet
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Dispatches a verified-only fact-check summary notification on a dedicated channel
     * without altering existing stock alert notifications.
     * Returns false when no VERIFIED claims exist.
     */
    fun sendFactCheckedAlertNotification(alert: FilteredFactCheckAlert): Boolean {
        if (!alert.shouldDispatchMainAlert || alert.verifiedItems.isEmpty()) {
            return false
        }
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val requestCode = ("factcheck:" + alert.report.checkedAt).hashCode()
        val pendingIntent = PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, FACT_CHECK_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(alert.mainAlertTitle)
            .setContentText(alert.mainAlertBody.lineSequence().firstOrNull().orEmpty())
            .setStyle(NotificationCompat.BigTextStyle().bigText(alert.mainAlertBody))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        return try {
            val notificationManager = NotificationManagerCompat.from(context)
            notificationManager.notify(requestCode, builder.build())
            true
        } catch (_: SecurityException) {
            false
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}
