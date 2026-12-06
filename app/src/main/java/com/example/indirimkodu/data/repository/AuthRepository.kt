package com.example.indirimkodu.data.repository

import com.example.indirimkodu.data.model.User
import com.example.indirimkodu.data.remote.FirestoreCollections
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * Firebase Authentication işlemleri. Her başarılı girişte users/{uid} dokümanının
 * var olduğundan emin oluruz (yoksa oluştururuz).
 */
class AuthRepository(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore
) {

    val currentUid: String? get() = auth.currentUser?.uid
    val currentEmail: String? get() = auth.currentUser?.email
    val isLoggedIn: Boolean get() = auth.currentUser != null

    /** Giriş/çıkış değiştikçe yeni değer yayar (null = çıkış yapılmış). */
    fun observeAuthState(): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser) }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    suspend fun registerWithEmail(
        displayName: String,
        email: String,
        password: String
    ): Result<Unit> = safeCall {
        val name = displayName.trim()
        validate(name.isNotEmpty()) { "Kullanıcı adı boş olamaz." }
        validate(email.isNotBlank()) { "E-posta boş olamaz." }
        validate(password.isNotEmpty()) { "Şifre boş olamaz." }

        val user = auth.createUserWithEmailAndPassword(email.trim(), password).await().user
            ?: throw IllegalStateException("Kullanıcı oluşturulamadı")

        user.updateProfile(
            UserProfileChangeRequest.Builder().setDisplayName(name).build()
        ).await()
        ensureUserDocument(user, name)
    }

    suspend fun signInWithEmail(email: String, password: String): Result<Unit> = safeCall {
        validate(email.isNotBlank()) { "E-posta boş olamaz." }
        validate(password.isNotEmpty()) { "Şifre boş olamaz." }

        val user = auth.signInWithEmailAndPassword(email.trim(), password).await().user
            ?: throw IllegalStateException("Giriş yapılamadı")
        ensureUserDocument(user)
    }

    /** Google ID token'ı arayüz katmanında (Credential Manager ile) alınır, burada Firebase'e verilir. */
    suspend fun signInWithGoogleIdToken(idToken: String): Result<Unit> = safeCall {
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        val user = auth.signInWithCredential(credential).await().user
            ?: throw IllegalStateException("Google ile giriş yapılamadı")
        ensureUserDocument(user)
    }

    suspend fun sendPasswordReset(email: String): Result<Unit> = safeCall {
        validate(email.isNotBlank()) { "E-posta boş olamaz." }
        auth.sendPasswordResetEmail(email.trim()).await()
        Unit
    }

    fun signOut() = auth.signOut()

    suspend fun ensureCurrentUserDocument() {
        val user = auth.currentUser ?: return
        ensureUserDocument(user)
    }


    public suspend fun ensureUserDocument(user: FirebaseUser, preferredName: String? = null) {
        val ref = firestore.collection(FirestoreCollections.USERS).document(user.uid)
        if (ref.get().await().exists()) return

        val name = preferredName
            ?: user.displayName?.takeIf { it.isNotBlank() }
            ?: user.email?.substringBefore("@")
            ?: "Kullanıcı"
        // sharedCount ve points varsayılan olarak 0, createdAt sunucu zamanı
        ref.set(User(displayName = name)).await()
    }
}