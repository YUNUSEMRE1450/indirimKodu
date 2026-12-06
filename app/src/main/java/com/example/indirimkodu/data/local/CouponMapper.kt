package com.example.indirimkodu.data.local

import com.example.indirimkodu.data.model.Coupon
import com.google.firebase.Timestamp
import java.util.Date

fun Coupon.toEntity(
    userId: String,
    savedAtMillis: Long = System.currentTimeMillis()
) = CouponEntity(
    id = id,
    userId = userId,
    brand = brand,
    code = code,
    description = description,
    category = category,
    minBasket = minBasket,
    expiresAtMillis = expiresAt?.toDate()?.time ?: 0L,
    workedCount = workedCount,
    failedCount = failedCount,
    savedAtMillis = savedAtMillis
)

fun CouponEntity.toCoupon() = Coupon(
    id = id,
    brand = brand,
    code = code,
    description = description,
    category = category,
    minBasket = minBasket,
    expiresAt = if (expiresAtMillis > 0) Timestamp(Date(expiresAtMillis)) else null,
    workedCount = workedCount,
    failedCount = failedCount
)
