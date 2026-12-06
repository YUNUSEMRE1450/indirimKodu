package com.example.indirimkodu.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.indirimkodu.data.model.Coupon
import com.example.indirimkodu.data.model.toStats
import com.example.indirimkodu.data.repository.AuthRepository
import com.example.indirimkodu.data.repository.CouponRepository
import com.example.indirimkodu.data.repository.UserRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn

data class ProfileUiState(
    val isLoading: Boolean = true,
    val displayName: String = "",
    val email: String = "",
    val sharedCount: Long = 0,
    val points: Long = 0,
    /** Çalıştı oylarının tüm oylara oranı; hiç oy yoksa null. */
    val reliabilityPercent: Int? = null,
    val coupons: List<Coupon> = emptyList()
)

class ProfileViewModel(
    private val authRepository: AuthRepository,
    userRepository: UserRepository,
    couponRepository: CouponRepository
) : ViewModel() {

    val uiState: StateFlow<ProfileUiState> = run {
        val uid = authRepository.currentUid
        if (uid == null) {
            flowOf(ProfileUiState(isLoading = false))
        } else {
            combine(
                userRepository.observeUser(uid).catch { emit(null) },
                couponRepository.observeUserCoupons(uid).catch { emit(emptyList()) }
            ) { user, coupons ->
                ProfileUiState(
                    isLoading = false,
                    displayName = user?.displayName?.takeIf { it.isNotBlank() }
                        ?: authRepository.currentEmail?.substringBefore("@").orEmpty(),
                    email = authRepository.currentEmail.orEmpty(),
                    sharedCount = user?.sharedCount ?: coupons.size.toLong(),
                    points = user?.points ?: 0L,
                    reliabilityPercent = coupons.toStats().reliabilityPercent,
                    coupons = coupons
                )
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileUiState())

    fun signOut() = authRepository.signOut()
}
