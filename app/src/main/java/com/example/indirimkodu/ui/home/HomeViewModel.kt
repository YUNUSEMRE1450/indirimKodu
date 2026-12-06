package com.example.indirimkodu.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.indirimkodu.data.model.Coupon
import com.example.indirimkodu.data.model.CouponCategory
import com.example.indirimkodu.data.model.CouponSort
import com.example.indirimkodu.data.repository.CouponRepository
import com.example.indirimkodu.data.repository.applyFilters
import com.example.indirimkodu.data.repository.toUserMessage
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn

data class HomeUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val coupons: List<Coupon> = emptyList(),
    val sort: CouponSort = CouponSort.NEWEST,
    val category: CouponCategory? = null,
    val query: String = ""
) {
    val hasActiveFilter: Boolean get() = category != null || query.isNotBlank()
}

/** Firestore'dan gelen ham durum (filtrelenmemiş). */
private sealed interface Feed {
    data object Loading : Feed
    data class Error(val message: String) : Feed
    data class Success(val coupons: List<Coupon>) : Feed
}

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(private val repository: CouponRepository) : ViewModel() {

    private val sort = MutableStateFlow(CouponSort.NEWEST)
    private val category = MutableStateFlow<CouponCategory?>(null)
    private val query = MutableStateFlow("")
    private val retryTrigger = MutableStateFlow(0)

    // Sıralama değişince (veya tekrar dene denince) eski dinleyici kapanır, yenisi açılır.
    private val feed: Flow<Feed> = combine(sort, retryTrigger) { currentSort, _ -> currentSort }
        .flatMapLatest { currentSort ->
            repository.observeCoupons(currentSort)
                .map<List<Coupon>, Feed> { Feed.Success(it) }
                .onStart { emit(Feed.Loading) }
                .catch { emit(Feed.Error(it.toUserMessage())) }
        }

    val uiState: StateFlow<HomeUiState> = combine(feed, sort, category, query) { feed, s, c, q ->
        when (feed) {
            Feed.Loading -> HomeUiState(isLoading = true, sort = s, category = c, query = q)
            is Feed.Error -> HomeUiState(isLoading = false, errorMessage = feed.message, sort = s, category = c, query = q)
            is Feed.Success -> HomeUiState(
                isLoading = false,
                coupons = feed.coupons.applyFilters(c, q),
                sort = s,
                category = c,
                query = q
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    fun setSort(value: CouponSort) { sort.value = value }
    fun setCategory(value: CouponCategory?) { category.value = value }
    fun setQuery(value: String) { query.value = value }
    fun retry() { retryTrigger.value += 1 }
}