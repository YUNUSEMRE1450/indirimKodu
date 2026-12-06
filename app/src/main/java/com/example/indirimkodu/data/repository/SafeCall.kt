package com.example.indirimkodu.data.repository

import kotlin.coroutines.cancellation.CancellationException

/**
 * Suspend bir işlemi çalıştırır, hata olursa fırlatmak yerine Result.failure döner.
 * CancellationException'ı yutmuyoruz: ekrandan çıkınca coroutine'in iptali düzgün çalışsın.
 */
suspend fun <T> safeCall(block: suspend () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
