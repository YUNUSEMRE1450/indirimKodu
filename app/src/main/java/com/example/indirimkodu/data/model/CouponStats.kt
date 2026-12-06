package com.example.indirimkodu.data.model

/**
 * Bir kullanıcının paylaştığı kuponların toplam oy istatistiği (profil ekranı için).
 * Güvenilirlik = çalıştı oylarının tüm oylara oranı. Hiç oy yoksa null (henüz hesaplanamaz).
 */
data class CouponStats(val totalWorked: Long, val totalFailed: Long) {
    val totalVotes: Long get() = totalWorked + totalFailed

    val reliabilityPercent: Int?
        get() = if (totalVotes == 0L) null else ((totalWorked * 100) / totalVotes).toInt()
}

fun List<Coupon>.toStats() = CouponStats(
    totalWorked = sumOf { it.workedCount },
    totalFailed = sumOf { it.failedCount }
)
