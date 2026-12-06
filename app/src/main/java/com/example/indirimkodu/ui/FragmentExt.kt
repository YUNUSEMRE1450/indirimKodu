package com.example.indirimkodu.ui

import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

/**
 * Flow'u yalnızca ekran görünürken (STARTED) toplar; ekran arka plana gidince toplama durur,
 * geri gelince kaldığı yerden devam eder. Fragment'larda tek satırda güvenli toplama sağlar.
 */
fun <T> Fragment.collectFlow(flow: Flow<T>, collector: (T) -> Unit) {
    viewLifecycleOwner.lifecycleScope.launch {
        viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            flow.collect { collector(it) }
        }
    }
}

fun Fragment.showMessage(message: String) {
    view?.let { Snackbar.make(it, message, Snackbar.LENGTH_LONG).show() }
}
