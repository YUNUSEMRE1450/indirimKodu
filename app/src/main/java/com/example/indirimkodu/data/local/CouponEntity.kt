package com.example.indirimkodu.data.local

import androidx.room.Entity

/** Çevrimdışı "Kaydedilenler" listesi için yerel kupon kaydı. */
@Entity(tableName = "saved_coupons", primaryKeys = ["id", "userId"])
data class CouponEntity(
    val id: String,
    val userId: String,
    val brand: String,
    val code: String,
    val description: String,
    val category: String,
    val minBasket: Double,
    val expiresAtMillis: Long,   // 0 = son kullanma tarihi yok
    val workedCount: Long,
    val failedCount: Long,
    val savedAtMillis: Long
)
