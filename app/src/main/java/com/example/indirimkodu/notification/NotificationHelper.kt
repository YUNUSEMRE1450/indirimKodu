package com.example.indirimkodu.notification

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.indirimkodu.MainActivity
import com.example.indirimkodu.R
import com.example.indirimkodu.data.model.Coupon
import com.example.indirimkodu.ui.common.CouponFormat

/** Bildirim kanalları ve bildirim gösterme işleri tek yerde. */
object NotificationHelper {

    /** Aynı id'yle gönderilen bildirim öncekinin yerine geçer; günlük hatırlatma üst üste birikmez. */
    private const val EXPIRY_NOTIFICATION_ID = 1001

    /** Android 8+ için kanallar (uygulama açılışında bir kez oluşturulması yeterli, tekrarı zararsız). */
    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java)

        val expiry = NotificationChannel(
            context.getString(R.string.channel_expiry_id),
            context.getString(R.string.channel_expiry_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply { description = context.getString(R.string.channel_expiry_description) }

        val newCoupons = NotificationChannel(
            context.getString(R.string.channel_new_coupons_id),
            context.getString(R.string.channel_new_coupons_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply { description = context.getString(R.string.channel_new_coupons_description) }

        manager.createNotificationChannels(listOf(expiry, newCoupons))
    }

    /** Android 13+ da bildirim izni verilmediyse true. */
    fun needsNotificationPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED

    /** Süresi yaklaşan kaydedilmiş kuponlar için tek bir özet bildirimi gösterir. */
    @SuppressLint("MissingPermission") // areNotificationsEnabled() izni zaten kontrol ediyor
    fun showExpiryReminder(context: Context, coupons: List<Coupon>) {
        if (coupons.isEmpty()) return
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return

        val title = if (coupons.size == 1) {
            context.getString(R.string.notif_expiry_title_single)
        } else {
            context.getString(R.string.notif_expiry_title_multi, coupons.size)
        }
        val lines = coupons.take(MAX_LINES).map { "${it.brand}: ${CouponFormat.daysLeft(it).orEmpty()}" }

        val notification = NotificationCompat.Builder(context, context.getString(R.string.channel_expiry_id))
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(lines.first())
            .setStyle(NotificationCompat.BigTextStyle().bigText(lines.joinToString("\n")))
            .setContentIntent(openAppIntent(context))
            .setAutoCancel(true)
            .build()

        manager.notify(EXPIRY_NOTIFICATION_ID, notification)
    }

    /** Firebase Cloud Messaging ile gelen "yeni kupon" mesajını gösterir. */
    @SuppressLint("MissingPermission")
    fun showNewCouponNotification(context: Context, title: String, body: String) {
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return

        val notification = NotificationCompat.Builder(context, context.getString(R.string.channel_new_coupons_id))
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(openAppIntent(context))
            .setAutoCancel(true)
            .build()

        manager.notify(System.currentTimeMillis().toInt(), notification)
    }

    private fun openAppIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    private const val MAX_LINES = 5
}
