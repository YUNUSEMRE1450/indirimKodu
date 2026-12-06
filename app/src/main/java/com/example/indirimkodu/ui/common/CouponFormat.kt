package com.example.indirimkodu.ui.common

import com.example.indirimkodu.data.model.Coupon
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

/** Kupon alanlarını ekranda gösterilecek Türkçe metinlere çevirir. */
object CouponFormat {

    private val locale: Locale = Locale.forLanguageTag("tr-TR")

    fun formatDate(millis: Long): String =
        SimpleDateFormat("d MMMM yyyy", locale).format(Date(millis))

    fun expiryDate(coupon: Coupon): String =
        coupon.expiresAt?.toDate()?.let { formatDate(it.time) } ?: "-"

    fun daysLeft(coupon: Coupon): String? {
        val expires = coupon.expiresAt?.toDate() ?: return null
        val diff = expires.time - System.currentTimeMillis()
        if (diff <= 0) return "Süresi doldu"
        return when (val days = TimeUnit.MILLISECONDS.toDays(diff)) {
            0L -> "Bugün bitiyor"
            1L -> "Yarın bitiyor"
            else -> "$days gün kaldı"
        }
    }

    /** Örn: "12 Aralık 2026 · 3 gün kaldı" */
    fun expiryText(coupon: Coupon): String {
        val date = expiryDate(coupon)
        val left = daysLeft(coupon)
        return if (left != null) "$date · $left" else date
    }

    fun formatMoney(amount: Double): String =
        if (amount % 1.0 == 0.0) "${amount.toLong()} ₺" else String.format(locale, "%.2f ₺", amount)

    fun minBasketText(coupon: Coupon): String =
        if (coupon.minBasket <= 0) "Minimum sepet tutarı yok"
        else "Min. sepet: ${formatMoney(coupon.minBasket)}"

    fun votesShort(coupon: Coupon): String =
        "${coupon.workedCount} çalıştı · ${coupon.failedCount} çalışmadı"

    fun votesSummary(coupon: Coupon): String =
        "${coupon.workedCount} kişi çalıştı, ${coupon.failedCount} kişi çalışmadı"
}
