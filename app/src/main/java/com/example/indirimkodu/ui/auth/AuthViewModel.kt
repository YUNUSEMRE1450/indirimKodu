package com.example.indirimkodu.ui.auth

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.indirimkodu.data.repository.AuthRepository
import com.example.indirimkodu.data.repository.toUserMessage
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val isLoading: Boolean = false,
    val isRegisterMode: Boolean = false,
    val nameError: String? = null,
    val emailError: String? = null,
    val passwordError: String? = null
)

/**
 * Giriş / kayıt mantığı. Başarılı girişten sonra yönlendirmeyi bu sınıf yapmaz:
 * MainActivity oturum durumunu dinleyip ana sayfaya geçer.
 */
class AuthViewModel(private val authRepository: AuthRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    // Tek seferlik mesajlar (Snackbar). Channel: ekran yokken gelen mesaj kaybolmaz.
    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages: Flow<String> = _messages.receiveAsFlow()

    fun toggleMode() {
        _uiState.update {
            it.copy(isRegisterMode = !it.isRegisterMode, nameError = null, emailError = null, passwordError = null)
        }
    }

    fun onInputChanged() {
        _uiState.update {
            if (it.nameError == null && it.emailError == null && it.passwordError == null) it
            else it.copy(nameError = null, emailError = null, passwordError = null)
        }
    }

    fun submit(name: String, email: String, password: String) {
        val state = _uiState.value
        if (state.isLoading) return

        val register = state.isRegisterMode
        val nameError = if (register && name.isBlank()) "Kullanıcı adı boş olamaz." else null
        val emailError = if (!Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) "Geçerli bir e-posta gir." else null
        val passwordError = when {
            password.isEmpty() -> "Şifre boş olamaz."
            register && password.length < 6 -> "Şifre en az 6 karakter olmalı."
            else -> null
        }
        if (nameError != null || emailError != null || passwordError != null) {
            _uiState.update { it.copy(nameError = nameError, emailError = emailError, passwordError = passwordError) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val result = if (register) {
                authRepository.registerWithEmail(name, email, password)
            } else {
                authRepository.signInWithEmail(email, password)
            }
            _uiState.update { it.copy(isLoading = false) }
            result.onFailure { _messages.trySend(it.toUserMessage()) }
        }
    }

    fun resetPassword(email: String) {
        if (!Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) {
            _uiState.update { it.copy(emailError = "Önce geçerli e-postanı yaz.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val result = authRepository.sendPasswordReset(email)
            _uiState.update { it.copy(isLoading = false) }
            result
                .onSuccess { _messages.trySend("Şifre sıfırlama bağlantısı e-postana gönderildi.") }
                .onFailure { _messages.trySend(it.toUserMessage()) }
        }
    }

    // ---- Google ile giriş: token'ı Fragment alır (Activity gerektirdiği için), Firebase'e burada veririz
    fun onGoogleStarted() {
        _uiState.update { it.copy(isLoading = true) }
    }

    /** message == null: kullanıcı pencereyi kapattı, hata gösterme. */
    fun onGoogleFailed(message: String?) {
        _uiState.update { it.copy(isLoading = false) }
        message?.let { _messages.trySend(it) }
    }

    fun signInWithGoogle(idToken: String) {
        viewModelScope.launch {
            authRepository.signInWithGoogleIdToken(idToken)
                .onFailure { _messages.trySend(it.toUserMessage()) }
            _uiState.update { it.copy(isLoading = false) }
        }
    }
}
