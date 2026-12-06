package com.example.indirimkodu.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CouponDao {

    @Query("SELECT * FROM saved_coupons WHERE userId = :userId ORDER BY savedAtMillis DESC")
    fun observeAll(userId: String): Flow<List<CouponEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM saved_coupons WHERE id = :id AND userId = :userId)")
    fun observeIsSaved(id: String, userId: String): Flow<Boolean>

    @Query("SELECT * FROM saved_coupons WHERE id = :id AND userId = :userId")
    fun observeById(id: String, userId: String): Flow<CouponEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(coupon: CouponEntity)

    @Query("DELETE FROM saved_coupons WHERE id = :id AND userId = :userId")
    suspend fun deleteById(id: String, userId: String)

    @Query(
        "SELECT * FROM saved_coupons " +
                "WHERE expiresAtMillis > 0 AND expiresAtMillis BETWEEN :fromMillis AND :toMillis " +
                "ORDER BY expiresAtMillis ASC"
    )
    suspend fun getExpiringBetween(fromMillis: Long, toMillis: Long): List<CouponEntity>
}