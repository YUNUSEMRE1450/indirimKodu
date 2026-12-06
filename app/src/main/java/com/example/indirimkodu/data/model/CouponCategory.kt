package com.example.indirimkodu.data.model

/**
 * Firestore'a enum'un `name` değeri yazılır (örn. "FOOD"); ekranda `label` gösterilir.
 * Yeni kategori eklemek için buraya satır eklemek yeterli.
 */
enum class CouponCategory(val label: String) {
    FOOD("Yemek"),
    GROCERY("Market"),
    FASHION("Moda"),
    ELECTRONICS("Elektronik"),
    TRAVEL("Seyahat"),
    OTHER("Diğer");

    companion object {
        fun fromName(name: String): CouponCategory =
            entries.firstOrNull { it.name == name } ?: OTHER
    }
}
