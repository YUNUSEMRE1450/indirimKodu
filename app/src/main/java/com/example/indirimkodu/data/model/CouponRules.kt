package com.example.indirimkodu.data.model

import java.util.Date

/** Kuponun pasife alınması ve süre kontrolü ile ilgili iş kuralları. */
object CouponRules {
    /** çalışmadı oyu çalıştı oyundan fazla olan veya çalışmadı oyu en az 5 kupon pasife alınır*/
    const val FAILED_VOTE_THRESHOLD = 5L

    /** Kupon paylaşan kullanıcıya verilen puan. */
    const val POINTS_PER_SHARED_COUPON = 10L

    fun shouldDeactivate(workedCount: Long, failedCount: Long): Boolean =
        failedCount >= FAILED_VOTE_THRESHOLD && failedCount > workedCount
}

/*
 * Hesaplanan özellikler data class'ın İÇİNE yazılmaz; Firestore getter'ları da
 * alan sanıp veritabanına yazmaya çalışır. Bu yüzden extension olarak tutuyoruz.
 */
val Coupon.isExpired: Boolean
    get() = expiresAt?.toDate()?.before(Date()) == true

val Coupon.categoryEnum: CouponCategory
    get() = CouponCategory.fromName(category)
