package com.example.indirimkodu.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.indirimkodu.data.local.toCoupon
import com.example.indirimkodu.di.appContainer
import com.example.indirimkodu.notification.NotificationHelper
import java.util.concurrent.TimeUnit

/**
 * Günde bir çalışır: Room'daki kayıtlı kuponlardan önümüzdeki 48 saatte süresi dolacak olanları
 * bulur ve tek bir özet bildirimi gösterir. İnternet gerekmez, yalnızca yerel veritabanını okur.
 */
class ExpiryReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val now = System.currentTimeMillis()
        val expiring = applicationContext.appContainer.couponDao
            .getExpiringBetween(now, now + WINDOW_MILLIS)
            .map { it.toCoupon() }

        NotificationHelper.showExpiryReminder(applicationContext, expiring)
        return Result.success()
    }

    private companion object {
        val WINDOW_MILLIS = TimeUnit.HOURS.toMillis(48)
    }
}
