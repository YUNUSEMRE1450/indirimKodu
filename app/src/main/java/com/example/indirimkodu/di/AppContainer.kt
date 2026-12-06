package com.example.indirimkodu.di

import android.content.Context
import androidx.room.Room
import com.example.indirimkodu.data.local.AppDatabase
import com.example.indirimkodu.data.local.CouponDao
import com.example.indirimkodu.data.repository.AuthRepository
import com.example.indirimkodu.data.repository.CouponRepository
import com.example.indirimkodu.data.repository.SavedCouponRepository
import com.example.indirimkodu.data.repository.UserRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

/**
 * Uygulamanın ortak nesnelerini (Firebase, Room, repository'ler) tek yerde tutar.
 * KuponApp içinde bir kez oluşturulur; ekranlar buradan ihtiyaç duyduklarını alır.
 * `by lazy`: nesne ilk kullanıldığında oluşturulur, sonra hep aynısı döner (singleton).
 */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }

    // Android'de Firestore çevrimdışı önbelleği varsayılan olarak açıktır.
    val firestore: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }

    private val database: AppDatabase by lazy {
        Room.databaseBuilder(appContext, AppDatabase::class.java, AppDatabase.DATABASE_NAME)
            .fallbackToDestructiveMigration()
            .build()
    }

    val couponDao: CouponDao by lazy { database.couponDao() }

    val authRepository: AuthRepository by lazy { AuthRepository(auth, firestore) }
    val couponRepository: CouponRepository by lazy { CouponRepository(auth, firestore) }
    val savedCouponRepository: SavedCouponRepository by lazy {
        SavedCouponRepository(couponDao, auth)
    }
    val userRepository: UserRepository by lazy { UserRepository(firestore) }
}
