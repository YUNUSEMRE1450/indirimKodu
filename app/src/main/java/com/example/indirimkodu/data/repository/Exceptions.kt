package com.example.indirimkodu.data.repository

/** Kullanıcıya olduğu gibi gösterilebilecek (Türkçe mesajlı) uygulama hataları. */
sealed class AppException(message: String) : Exception(message)

class NotLoggedInException : AppException("Bu işlem için giriş yapmalısın.")
class ValidationException(message: String) : AppException(message)
class DuplicateCouponException : AppException("Bu marka için bu kupon kodu zaten eklenmiş.")
class CouponNotFoundException : AppException("Kupon bulunamadı veya silinmiş.")
class OwnCouponVoteException : AppException("Kendi eklediğin kupona oy veremezsin.")
class AlreadyReportedException : AppException("Bu kuponu zaten şikayet ettin.")

internal inline fun validate(condition: Boolean, message: () -> String) {
    if (!condition) throw ValidationException(message())
}

fun Throwable.toUserMessage(): String = when (this) {
    is AppException -> message ?: "Beklenmeyen bir hata oluştu."
    else -> localizedMessage ?: message ?: "Bağlantı hatası veya beklenmeyen bir durum oluştu."
}
