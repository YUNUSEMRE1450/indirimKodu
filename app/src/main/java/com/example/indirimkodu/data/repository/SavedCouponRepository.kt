package com.example.indirimkodu.data.repository

import com.example.indirimkodu.data.local.CouponDao
import com.example.indirimkodu.data.local.toCoupon
import com.example.indirimkodu.data.local.toEntity
import com.example.indirimkodu.data.model.Coupon
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/** Kaydedilenler: Room'da tutulduğu için internet yokken de görüntülenir. */
class SavedCouponRepository(
    private val dao: CouponDao,
    private val auth: FirebaseAuth
) {
    private val currentUid: String? get() = auth.currentUser?.uid

    fun observeSaved(): Flow<List<Coupon>> {
        val uid = currentUid ?: return flowOf(emptyList())
        return dao.observeAll(uid).map { list -> list.map { it.toCoupon() } }
    }

    fun observeIsSaved(couponId: String): Flow<Boolean> {
        val uid = currentUid ?: return flowOf(false)
        return dao.observeIsSaved(couponId, uid)
    }

    fun observeSavedCoupon(couponId: String): Flow<Coupon?> {
        val uid = currentUid ?: return flowOf(null)
        return dao.observeById(couponId, uid).map { it?.toCoupon() }
    }

    suspend fun save(coupon: Coupon) {
        val uid = currentUid ?: return
        dao.insert(coupon.toEntity(userId = uid))
    }

    suspend fun remove(couponId: String) {
        val uid = currentUid ?: return
        dao.deleteById(couponId, uid)
    }

    suspend fun toggle(coupon: Coupon, currentlySaved: Boolean) {
        if (currentlySaved) remove(coupon.id) else save(coupon)
    }
}
