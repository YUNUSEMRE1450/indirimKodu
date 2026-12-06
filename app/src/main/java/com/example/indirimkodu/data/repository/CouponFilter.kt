package com.example.indirimkodu.data.repository

import com.example.indirimkodu.data.model.Coupon
import com.example.indirimkodu.data.model.CouponCategory
import java.util.Locale

/**
 * Kategori ve arama filtresi (marka / kod / açıklama). Firestore'da metin araması olmadığı için
 * bellekte yapılır. Arama Türkçe karakterlere duyarsızdır: "calisan" → "Çalışan" bulur.
 */
fun List<Coupon>.applyFilters(category: CouponCategory?, query: String): List<Coupon> {
    val q = query.trim().normalizeForSearch()
    return filter { coupon ->
        val categoryOk = category == null || coupon.category == category.name
        val queryOk = q.isEmpty() ||
                coupon.brand.normalizeForSearch().contains(q) ||
                coupon.code.normalizeForSearch().contains(q) ||
                coupon.description.normalizeForSearch().contains(q)
        categoryOk && queryOk
    }
}

private fun String.normalizeForSearch(): String =
    replace('İ', 'i').replace('I', 'i').replace('ı', 'i')
        .lowercase(Locale.ROOT)
        .replace('ş', 's').replace('ğ', 'g').replace('ü', 'u')
        .replace('ö', 'o').replace('ç', 'c')
