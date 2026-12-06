package com.example.indirimkodu.data.model

/** Ana ekrandaki sıralama seçenekleri. */
enum class CouponSort(val label: String) {
    NEWEST("En Yeni"),
    MOST_VOTED("En Çok Oy Alan"),
    EXPIRING_SOON("Bitmek Üzere Olan")
}
