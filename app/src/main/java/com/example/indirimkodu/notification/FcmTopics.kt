package com.example.indirimkodu.notification

import com.google.firebase.messaging.FirebaseMessaging

/**
 * Yeni kupon bildirimleri "konu" (topic) aboneliğiyle çalışır: kullanıcıya özel token saklamaya
 * gerek kalmaz. Mesajı gönderen taraf (ör. Cloud Function veya Firebase Konsolu) "new_coupons"
 * konusuna gönderir; abone olan herkes alır.
 */
object FcmTopics {
    const val NEW_COUPONS = "new_coupons"

    fun subscribe() {
        FirebaseMessaging.getInstance().subscribeToTopic(NEW_COUPONS)
    }

    fun unsubscribe() {
        FirebaseMessaging.getInstance().unsubscribeFromTopic(NEW_COUPONS)
    }
}
