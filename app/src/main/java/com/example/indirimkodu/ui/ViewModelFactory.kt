package com.example.indirimkodu.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

/**
 * Constructor'ında parametre alan ViewModel'leri oluşturmak için küçük, genel bir Factory.
 * Kullanım (Fragment içinde):
 *   private val viewModel: HomeViewModel by viewModels {
 *       ViewModelFactory { HomeViewModel(appContainer.couponRepository) }
 *   }
 */
class ViewModelFactory<VM : ViewModel>(private val creator: () -> VM) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = creator() as T
}
