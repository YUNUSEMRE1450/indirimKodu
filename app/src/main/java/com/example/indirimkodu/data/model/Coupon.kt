package com.example.indirimkodu.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

/**
 * Firestore: coupons/{couponId}
 *
 * NOT: `isActive` alanı Kotlin'de "is" ile başladığı için Firestore bunu "active" diye okur.
 * @get/@set:PropertyName ile alan adını "isActive" olarak sabitliyoruz.
 */
data class Coupon(
    @DocumentId val id: String = "",
    val brand: String = "",
    val code: String = "",
    val description: String = "",
    val category: String = CouponCategory.OTHER.name,
    val minBasket: Double = 0.0,
    val expiresAt: Timestamp? = null,
    val createdBy: String = "",
    val workedCount: Long = 0,
    val failedCount: Long = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @get:PropertyName("isActive") @set:PropertyName("isActive")
    var isActive: Boolean = true
)
