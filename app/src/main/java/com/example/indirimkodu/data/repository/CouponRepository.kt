package com.example.indirimkodu.data.repository

import com.example.indirimkodu.data.model.Coupon
import com.example.indirimkodu.data.model.CouponCategory
import com.example.indirimkodu.data.model.CouponRules
import com.example.indirimkodu.data.model.CouponSort
import com.example.indirimkodu.data.model.Report
import com.example.indirimkodu.data.model.Vote
import com.example.indirimkodu.data.model.VoteValue
import com.example.indirimkodu.data.model.isExpired
import com.example.indirimkodu.data.remote.FirestoreCollections
import com.example.indirimkodu.data.remote.FirestoreFields
import com.example.indirimkodu.data.remote.snapshotFlow
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest
import java.util.Date
import java.util.Locale

class CouponRepository(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore
) {

    private val coupons get() = firestore.collection(FirestoreCollections.COUPONS)
    private val users get() = firestore.collection(FirestoreCollections.USERS)
    private val currentUid: String? get() = auth.currentUser?.uid

    // ------------------------------------------------------------------ OKUMA

    /**
     * Ana ekran akışı. Sadece aktif kuponlar gelir; sıralama sunucuda yapılır.
     * Kategori ve arama filtresi bellekte yapılır (bkz. CouponFilter.kt).
     * Süresi dolanlar ekranda hiç görünmesin diye burada da ayıklanır.
     *
     * Gerekli Firestore bileşik indeksleri (coupons):
     *   isActive ↑ + createdAt ↓   |   isActive ↑ + workedCount ↓   |   isActive ↑ + expiresAt ↑
     */
    fun observeCoupons(sort: CouponSort): Flow<List<Coupon>> {
        val base = coupons.whereEqualTo(FirestoreFields.IS_ACTIVE, true)
        val query = when (sort) {
            CouponSort.NEWEST ->
                base.orderBy(FirestoreFields.CREATED_AT, Query.Direction.DESCENDING)
            CouponSort.MOST_VOTED ->
                base.orderBy(FirestoreFields.WORKED_COUNT, Query.Direction.DESCENDING)
            CouponSort.EXPIRING_SOON ->
                base.whereGreaterThan(FirestoreFields.EXPIRES_AT, Timestamp.now())
                    .orderBy(FirestoreFields.EXPIRES_AT, Query.Direction.ASCENDING)
        }.limit(FEED_LIMIT)

        return query.snapshotFlow(Coupon::class.java)
            .map { list -> list.filterNot { it.isExpired } }
    }

    /** Detay ekranı: sayaçlar (çalıştı/çalışmadı) canlı güncellenir. */
    fun observeCoupon(couponId: String): Flow<Coupon?> =
        coupons.document(couponId).snapshotFlow(Coupon::class.java)

    /** Kullanıcının bu kupona verdiği oy: "worked", "failed" ya da null (oy vermemiş). */
    fun observeMyVote(couponId: String): Flow<String?> {
        val uid = currentUid ?: return flowOf(null)
        return coupons.document(couponId)
            .collection(FirestoreCollections.VOTES).document(uid)
            .snapshotFlow(Vote::class.java)
            .map { it?.value }
    }

    /** Profil ekranı: kullanıcının paylaştığı tüm kuponlar (pasifler dahil), yeniden eskiye. */
    fun observeUserCoupons(uid: String): Flow<List<Coupon>> =
        coupons.whereEqualTo(FirestoreFields.CREATED_BY, uid)
            .snapshotFlow(Coupon::class.java)
            // Henüz sunucu zamanı gelmemiş (createdAt == null) en yeni sayılır
            .map { list -> list.sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE } }

    // ------------------------------------------------------------------ KUPON EKLEME

    /**
     * Kupon ekler. Mükerrer kontrolü için doküman id'sini "marka + kod"un SHA-256 özetinden üretiriz:
     * aynı marka+kod her zaman aynı id'ye denk gelir. Transaction içinde "bu id var mı?" bakıp
     * yoksa yazdığımız için iki kişi aynı anda eklese bile yalnızca biri başarılı olur.
     * (Büyük/küçük harf farkı önemsenmez; farklı marka aynı kodu kullanabilir.)
     * Aynı transaction'da kullanıcının paylaşım sayısı ve puanı da artar.
     */
    suspend fun addCoupon(
        brand: String,
        code: String,
        description: String,
        category: CouponCategory,
        minBasket: Double,
        expiresAt: Date
    ): Result<String> = safeCall {
        val uid = currentUid ?: throw NotLoggedInException()
        val cleanBrand = brand.trim()
        val cleanCode = code.trim()
        validate(cleanBrand.isNotEmpty()) { "Marka boş olamaz." }
        validate(cleanCode.isNotEmpty()) { "Kupon kodu boş olamaz." }
        validate(minBasket >= 0) { "Minimum sepet tutarı negatif olamaz." }
        validate(expiresAt.after(Date())) { "Son kullanma tarihi gelecekte olmalı." }

        val couponId = couponIdFor(cleanBrand, cleanCode)
        val couponRef = coupons.document(couponId)
        val userRef = users.document(uid)

        val coupon = Coupon(
            brand = cleanBrand,
            code = cleanCode,
            description = description.trim(),
            category = category.name,
            minBasket = minBasket,
            expiresAt = Timestamp(expiresAt),
            createdBy = uid
            // createdAt: @ServerTimestamp ile sunucu yazar; sayaçlar 0, isActive true
        )

        firestore.runTransaction { tx ->
            if (tx.get(couponRef).exists()) throw DuplicateCouponException()
            tx.set(couponRef, coupon)
            tx.update(
                userRef,
                mapOf(
                    FirestoreFields.SHARED_COUNT to FieldValue.increment(1),
                    FirestoreFields.POINTS to FieldValue.increment(CouponRules.POINTS_PER_SHARED_COUPON)
                )
            )
            null
        }.await()

        couponId
    }

    private fun couponIdFor(brand: String, code: String): String {
        val key = "${brand.lowercase(Locale.ROOT)}|${code.uppercase(Locale.ROOT)}"
        return MessageDigest.getInstance("SHA-256")
            .digest(key.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    }

    // ------------------------------------------------------------------ OYLAMA

    /**
     * "Çalıştı / Çalışmadı" oyu. Tek Firestore Transaction içinde:
     *  1) kuponu ve kullanıcının eski oyunu okur,
     *  2) oy dokümanını (coupons/{id}/votes/{uid}) yazar — doküman id'si uid olduğu için kişi başı tek oy,
     *  3) eski oy varsa onun sayacını düşürür, yenisinin sayacını artırır (oy değiştirme),
     *  4) eşik aşıldıysa kuponu pasife alır (oylar geri dönerse tekrar aktifleşir).
     * Transaction, iki kişi aynı anda oy verse bile sayaçların doğru kalmasını sağlar:
     * araya başka yazma girerse Firestore işlemi otomatik baştan dener.
     */
    suspend fun vote(couponId: String, value: String): Result<Unit> = safeCall {
        validate(value == VoteValue.WORKED || value == VoteValue.FAILED) { "Geçersiz oy." }
        val uid = currentUid ?: throw NotLoggedInException()

        val couponRef = coupons.document(couponId)
        val voteRef = couponRef.collection(FirestoreCollections.VOTES).document(uid)

        firestore.runTransaction { tx ->
            // Transaction kuralı: önce TÜM okumalar, sonra yazmalar
            val couponSnap = tx.get(couponRef)
            val oldValue = tx.get(voteRef).getString("value")   // oy yoksa null

            if (!couponSnap.exists()) throw CouponNotFoundException()
            if (couponSnap.getString(FirestoreFields.CREATED_BY) == uid) throw OwnCouponVoteException()
            if (oldValue == value) return@runTransaction null   // aynı oy: yapılacak bir şey yok

            var worked = couponSnap.getLong(FirestoreFields.WORKED_COUNT) ?: 0L
            var failed = couponSnap.getLong(FirestoreFields.FAILED_COUNT) ?: 0L

            when (oldValue) {
                VoteValue.WORKED -> worked -= 1
                VoteValue.FAILED -> failed -= 1
            }
            when (value) {
                VoteValue.WORKED -> worked += 1
                VoteValue.FAILED -> failed += 1
            }
            worked = maxOf(worked, 0L)
            failed = maxOf(failed, 0L)

            tx.set(voteRef, Vote(value = value))   // createdAt sunucu zamanı
            tx.update(
                couponRef,
                mapOf(
                    FirestoreFields.WORKED_COUNT to worked,
                    FirestoreFields.FAILED_COUNT to failed,
                    FirestoreFields.IS_ACTIVE to !CouponRules.shouldDeactivate(worked, failed)
                )
            )
            null
        }.await()
        Unit
    }

    // ------------------------------------------------------------------ ŞİKAYET

    /** reports/{kuponId_uid}: id'de uid olduğu için bir kullanıcı bir kuponu bir kez şikayet edebilir. */
    suspend fun reportCoupon(couponId: String, reason: String): Result<Unit> = safeCall {
        val uid = currentUid ?: throw NotLoggedInException()
        val cleanReason = reason.trim()
        validate(cleanReason.isNotEmpty()) { "Şikayet nedeni boş olamaz." }

        val reportRef = firestore.collection(FirestoreCollections.REPORTS).document("${couponId}_$uid")
        val report = Report(couponId = couponId, reportedBy = uid, reason = cleanReason)

        firestore.runTransaction { tx ->
            if (tx.get(reportRef).exists()) throw AlreadyReportedException()
            tx.set(reportRef, report)
            null
        }.await()
        Unit
    }

    companion object {
        /** Ana ekranda bir seferde en fazla bu kadar kupon dinlenir (sayfalama ileride eklenebilir). */
        const val FEED_LIMIT = 100L
    }
}