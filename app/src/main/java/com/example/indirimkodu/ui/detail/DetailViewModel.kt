package com.example.indirimkodu.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.indirimkodu.data.model.Coupon
import com.example.indirimkodu.data.model.VoteValue
import com.example.indirimkodu.data.repository.AuthRepository
import com.example.indirimkodu.data.repository.CouponRepository
import com.example.indirimkodu.data.repository.SavedCouponRepository
import com.example.indirimkodu.data.repository.safeCall
import com.example.indirimkodu.data.repository.toUserMessage
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DetailUiState(
    val isLoading: Boolean = true,
    val coupon: Coupon? = null,
    /** Firestore'dan alınamadı, Room'daki kayıtlı kopya gösteriliyor. */
    val isOfflineCopy: Boolean = false,
    val myVote: String? = null,
    val isSaved: Boolean = false,
    val isOwnCoupon: Boolean = false,
    val isBusy: Boolean = false
)

class DetailViewModel(
    private val couponId: String,
    private val couponRepository: CouponRepository,
    private val savedCouponRepository: SavedCouponRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val busy = MutableStateFlow(false)

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages: Flow<String> = _messages.receiveAsFlow()

    private val remoteCoupon: Flow<Coupon?> = couponRepository.observeCoupon(couponId)
        .catch { error ->
            _messages.trySend(error.toUserMessage())
            emit(null)
        }
    private val savedCopy: Flow<Coupon?> = savedCouponRepository.observeSavedCoupon(couponId)
    private val myVote: Flow<String?> = couponRepository.observeMyVote(couponId)
        .catch { emit(null) }

    val uiState: StateFlow<DetailUiState> =
        combine(remoteCoupon, savedCopy, myVote, busy) { remote, saved, vote, isBusy ->
            // Önce canlı veri; yoksa (internet yok / bulunamadı) kayıtlı kopya
            val coupon = remote ?: saved
            DetailUiState(
                isLoading = false,
                coupon = coupon,
                isOfflineCopy = remote == null && saved != null,
                myVote = vote,
                isSaved = saved != null,
                isOwnCoupon = coupon != null &&
                        coupon.createdBy.isNotEmpty() &&
                        coupon.createdBy == authRepository.currentUid,
                isBusy = isBusy
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DetailUiState())

    fun vote(value: String) {
        if (busy.value) return
        viewModelScope.launch {
            busy.value = true
            couponRepository.vote(couponId, value)
                .onSuccess {
                    _messages.trySend(
                        if (value == VoteValue.WORKED) "Oyun kaydedildi: Çalıştı" else "Oyun kaydedildi: Çalışmadı"
                    )
                }
                .onFailure { _messages.trySend(it.toUserMessage()) }
            busy.value = false
        }
    }

    fun toggleSave() {
        val state = uiState.value
        val coupon = state.coupon ?: return
        viewModelScope.launch {
            safeCall { savedCouponRepository.toggle(coupon, state.isSaved) }
                .onSuccess {
                    _messages.trySend(if (state.isSaved) "Kaydedilenlerden çıkarıldı" else "Kaydedilenlere eklendi")
                }
                .onFailure { _messages.trySend(it.toUserMessage()) }
        }
    }

    fun report(reason: String) {
        if (busy.value) return
        viewModelScope.launch {
            busy.value = true
            couponRepository.reportCoupon(couponId, reason)
                .onSuccess { _messages.trySend("Şikayetin alındı, teşekkürler.") }
                .onFailure { _messages.trySend(it.toUserMessage()) }
            busy.value = false
        }
    }
}
