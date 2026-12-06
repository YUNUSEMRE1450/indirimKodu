package com.example.indirimkodu.data.repository

import com.example.indirimkodu.data.model.User
import com.example.indirimkodu.data.remote.FirestoreCollections
import com.example.indirimkodu.data.remote.snapshotFlow
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.Flow

class UserRepository(private val firestore: FirebaseFirestore) {

    /** Profil ekranı: paylaşılan kupon sayısı ve puan değişince otomatik güncellenir. */
    fun observeUser(uid: String): Flow<User?> =
        firestore.collection(FirestoreCollections.USERS).document(uid)
            .snapshotFlow(User::class.java)
}
