package com.example.indirimkodu.data.remote

/** Koleksiyon ve alan adlarını tek yerde tutarak yazım hatalarını önlüyoruz. */
object FirestoreCollections {
    const val USERS = "users"
    const val COUPONS = "coupons"
    const val VOTES = "votes"
    const val REPORTS = "reports"
}

object FirestoreFields {
    const val CODE = "code"
    const val CATEGORY = "category"
    const val CREATED_AT = "createdAt"
    const val CREATED_BY = "createdBy"
    const val EXPIRES_AT = "expiresAt"
    const val WORKED_COUNT = "workedCount"
    const val FAILED_COUNT = "failedCount"
    const val IS_ACTIVE = "isActive"
    const val SHARED_COUNT = "sharedCount"
    const val POINTS = "points"
}
