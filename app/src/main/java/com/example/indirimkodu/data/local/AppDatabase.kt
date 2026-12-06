package com.example.indirimkodu.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [CouponEntity::class],
    version = 2,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun couponDao(): CouponDao

    companion object {
        const val DATABASE_NAME = "kupon_db"
    }
}
