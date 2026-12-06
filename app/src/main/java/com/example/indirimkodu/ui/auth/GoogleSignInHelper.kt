package com.example.indirimkodu.ui.auth

import android.app.Activity
import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.ClearCredentialException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.indirimkodu.data.repository.toUserMessage
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential

/**
 * "Google ile devam et" butonu için Credential Manager sarmalayıcısı.
 * Pencereyi göstermek için bir Activity gerekir; bu yüzden Repository'de değil arayüz katmanında.
 */
class GoogleSignInHelper(context: Context) {

    private val credentialManager = CredentialManager.create(context.applicationContext)

    /** Google hesap seçici açılır, seçilen hesabın ID token'ı döner. */
    suspend fun requestIdToken(activity: Activity, webClientId: String): String {
        val option = GetSignInWithGoogleOption.Builder(webClientId).build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()

        val credential = credentialManager.getCredential(activity, request).credential
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            return GoogleIdTokenCredential.createFrom(credential.data).idToken
        }
        throw IllegalStateException("Beklenmeyen kimlik bilgisi türü")
    }

    /** Çıkış yaparken Google tarafındaki oturum izini de temizler. */
    suspend fun clearCredentialState() {
        try {
            credentialManager.clearCredentialState(ClearCredentialStateRequest())
        } catch (e: ClearCredentialException) {
            // Temizlenemese de çıkış yapılmasını engellemiyoruz
        }
    }
}

fun googleErrorMessage(error: Throwable): String = when (error) {
    is NoCredentialException -> "Cihazda kullanılabilir bir Google hesabı bulunamadı."
    is GetCredentialException -> "Google ile giriş başarısız oldu. Lütfen tekrar dene."
    else -> error.toUserMessage()
}