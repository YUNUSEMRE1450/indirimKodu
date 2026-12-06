

package com.example.indirimkodu.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ServerTimestamp

/** Firestore: reports/{reportId} */
data class Report(
    @DocumentId val id: String = "",
    val couponId: String = "",
    val reportedBy: String = "",
    val reason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
