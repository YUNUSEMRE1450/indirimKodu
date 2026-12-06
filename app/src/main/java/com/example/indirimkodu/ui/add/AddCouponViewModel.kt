package com.example.indirimkodu.ui.add

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.indirimkodu.data.model.CouponCategory
import com.example.indirimkodu.data.repository.CouponRepository
import com.example.indirimkodu.data.repository.DuplicateCouponException
import com.example.indirimkodu.data.repository.toUserMessage
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Date

data class AddCouponUiState(
    val isSaving: Boolean = false,
    val category: CouponCategory? = null,
    val expiresAtMillis: Long? = null,
    val brandError: String? = null,
    val codeError: String? = null,
    val categoryError: String? = null,
    val minBasketError: String? = null,
    val expiryError: String? = null
)

sealed interface AddCouponEvent {
    data class ShowMessage(val text: String) : AddCouponEvent
    data object Saved : AddCouponEvent
}

class AddCouponViewModel(private val couponRepository: CouponRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(AddCouponUiState())
    val uiState: StateFlow<AddCouponUiState> = _uiState.asStateFlow()

    private val _events = Channel<AddCouponEvent>(Channel.BUFFERED)
    val events: Flow<AddCouponEvent> = _events.receiveAsFlow()

    fun setCategory(category: CouponCategory) {
        _uiState.update { it.copy(category = category, categoryError = null) }
    }

    fun setExpiry(millis: Long) {
        _uiState.update { it.copy(expiresAtMillis = millis, expiryError = null) }
    }

    fun onInputChanged() {
        _uiState.update { it.copy(brandError = null, codeError = null, minBasketError = null) }
    }

    fun submit(brand: String, code: String, description: String, minBasketText: String) {
        val state = _uiState.value
        if (state.isSaving) return

        val brandError = if (brand.isBlank()) "Marka boş olamaz." else null
        val codeError = if (code.isBlank()) "Kupon kodu boş olamaz." else null
        val categoryError = if (state.category == null) "Kategori seç." else null
        val expiryError = when {
            state.expiresAtMillis == null -> "Son kullanma tarihi seç."
            state.expiresAtMillis <= System.currentTimeMillis() -> "Tarih gelecekte olmalı."
            else -> null
        }
        // Boş bırakılabilir (0 = minimum yok); virgül veya nokta kabul edilir
        val minBasket = if (minBasketText.isBlank()) 0.0
        else minBasketText.trim().replace(',', '.').toDoubleOrNull()
        val minBasketError = if (minBasket == null || minBasket < 0) "Geçerli bir tutar gir." else null

        if (brandError != null || codeError != null || categoryError != null ||
            expiryError != null || minBasketError != null
        ) {
            _uiState.update {
                it.copy(
                    brandError = brandError,
                    codeError = codeError,
                    categoryError = categoryError,
                    expiryError = expiryError,
                    minBasketError = minBasketError
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            val result = couponRepository.addCoupon(
                brand = brand,
                code = code,
                description = description,
                category = state.category!!,
                minBasket = minBasket!!,
                expiresAt = Date(state.expiresAtMillis!!)
            )
            _uiState.update { it.copy(isSaving = false) }

            result
                .onSuccess { _events.trySend(AddCouponEvent.Saved) }
                .onFailure { error ->
                    val isDuplicate = generateSequence<Throwable>(error) { it.cause }
                        .any { it is DuplicateCouponException }
                    if (isDuplicate) {
                        // Mükerrer kod: hatayı doğrudan kod alanında göster
                        _uiState.update { it.copy(codeError = error.toUserMessage()) }
                    } else {
                        _events.trySend(AddCouponEvent.ShowMessage(error.toUserMessage()))
                    }
                }
        }
    }
}
