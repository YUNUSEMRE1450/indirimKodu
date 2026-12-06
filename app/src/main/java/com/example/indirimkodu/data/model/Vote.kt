package com.example.indirimkodu.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ServerTimestamp

/**
 * Firestore: coupons/{couponId}/votes/{uid}
 * Doküman id'si kullanıcının uid'si olduğu için bir kullanıcı bir kupona en fazla 1 oy verebilir.
 */
data class Vote(
    @DocumentId val uid: String = "",
    val value: String = VoteValue.WORKED,
    @ServerTimestamp val createdAt: Timestamp? = null
)

object VoteValue {
    const val WORKED = "worked"
    const val FAILED = "failed"
}