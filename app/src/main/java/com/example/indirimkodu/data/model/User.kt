package com.example.indirimkodu.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ServerTimestamp

/**
 * Firestore: users/{uid}
 * Firestore'un nesneye çevirebilmesi için tüm alanların varsayılan değeri olmalı (boş constructor).
 */
data class User(
    @DocumentId val uid: String = "",
    val displayName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    val sharedCount: Long = 0,
    val points: Long = 0
)
