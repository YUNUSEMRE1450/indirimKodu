package com.example.indirimkodu.di



import android.content.Context
import androidx.fragment.app.Fragment
import com.example.indirimkodu.KuponApp

/** Context'ten, Fragment'tan ve Worker'dan `appContainer` ile ortak nesnelere ulaşmak için. */
val Context.appContainer: AppContainer
    get() = (applicationContext as KuponApp).container

val Fragment.appContainer: AppContainer
    get() = requireContext().appContainer
