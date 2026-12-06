package com.example.indirimkodu.data.remote

import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * Firestore'un gerçek zamanlı dinleyicisini (SnapshotListener) Flow'a çevirir.
 * Flow toplanmaya başlayınca dinleme başlar, toplama bitince (awaitClose) dinleyici kaldırılır.
 */
fun <T : Any> Query.snapshotFlow(clazz: Class<T>): Flow<List<T>> = callbackFlow {
    val registration = addSnapshotListener { snapshot, error ->
        if (error != null) {
            close(error)
            return@addSnapshotListener
        }
        trySend(snapshot?.toObjects(clazz).orEmpty())
    }
    awaitClose { registration.remove() }
}

fun <T : Any> DocumentReference.snapshotFlow(clazz: Class<T>): Flow<T?> = callbackFlow {
    val registration = addSnapshotListener { snapshot, error ->
        if (error != null) {
            close(error)
            return@addSnapshotListener
        }
        trySend(snapshot?.toObject(clazz))
    }
    awaitClose { registration.remove() }
}
