package com.example.indirimkodu.notification

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/**
 * FCM mesajlarını karşılar. Uygulama arka plandayken "bildirim" türündeki mesajları sistem
 * kendisi gösterir (kanal ve ikon manifestteki varsayılanlardan gelir); bu sınıf, uygulama
 * ÖN PLANDAYKEN gelen mesajları ve "veri" türündeki mesajları gösterir.
 */
class KuponMessagingService : FirebaseMessagingService() {

    override fun onMessageReceived(message: RemoteMessage) {
        val title = message.notification?.title ?: message.data["title"] ?: return
        val body = message.notification?.body ?: message.data["body"].orEmpty()
        NotificationHelper.showNewCouponNotification(applicationContext, title, body)
    }

    override fun onNewToken(token: String) {
        // Konu aboneliği token'dan bağımsız olduğu için şimdilik yapılacak bir şey yok.
        // Kullanıcıya özel bildirim eklenirse token burada Firestore'a yazılır.
    }
}
