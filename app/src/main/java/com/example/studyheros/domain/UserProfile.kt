package com.example.studyheros.domain

/**
 * Dữ liệu hồ sơ `users/{uid}` trên Firestore, khớp với `validUser` trong firebase/firestore.rules
 * (chỉ các khoá được phép, tên 1–60 ký tự).
 */
object UserProfile {
    const val MAX_NAME = 60

    fun displayName(account: Account) = account.displayName.trim().take(MAX_NAME).ifEmpty { "Bạn" }

    /** Hồ sơ tạo lần đầu đăng nhập: [createdAt]/[lastLoginAt] là giá trị thời gian của Firestore. */
    fun newProfile(account: Account, createdAt: Any, nowMillis: Long): Map<String, Any?> = mapOf(
        "displayName" to displayName(account),
        "email" to account.email,
        "photoUrl" to account.photoUrl,
        "createdAt" to createdAt,
        "lastLoginAt" to createdAt,
        "updatedAt" to nowMillis,
    )

    /** Mỗi lần đăng nhập: cập nhật tên/email/ảnh (có thể đã đổi bên Google), không đụng XP. */
    fun loginUpdate(account: Account, lastLoginAt: Any, nowMillis: Long): Map<String, Any?> = mapOf(
        "displayName" to displayName(account),
        "email" to account.email,
        "photoUrl" to account.photoUrl,
        "lastLoginAt" to lastLoginAt,
        "updatedAt" to nowMillis,
    )
}
