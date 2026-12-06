package com.example.indirimkodu.ui.saved

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.indirimkodu.data.model.Coupon
import com.example.indirimkodu.data.repository.SavedCouponRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class SavedViewModel(repository: SavedCouponRepository) : ViewModel() {

    /** null: Room henüz yanıt vermedi (yükleniyor). Liste Room'dan geldiği için internet gerekmez. */
    val coupons: StateFlow<List<Coupon>?> = repository.observeSaved()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}
