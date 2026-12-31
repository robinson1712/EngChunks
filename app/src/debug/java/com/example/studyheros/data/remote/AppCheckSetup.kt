package com.example.studyheros.data.remote

import com.example.studyheros.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.debug.internal.StorageHelper

/**
 * App Check bản debug: in "debug token" ra Logcat (thẻ DebugAppCheckProvider) lần đầu chạy;
 * thêm token đó trong Firebase Console > App Check > Manage debug tokens thì máy này mới gọi được AI.
 *
 * SDK lưu token riêng cho từng FirebaseApp nên có project riêng cho Gemini thì Logcat in hai token; mỗi token đăng ký ở đúng
 * project ghi trong đường dẫn Console in kèm nó.
 *
 * APK demo (build với `-PaiDebugToken`) mang sẵn một token đã đăng ký ở project gọi Gemini, nên máy nào cài cũng dùng được luôn.
 */
internal fun installAppCheck(app: FirebaseApp) {
    val callsGemini = BuildConfig.AI_APP_ID.isEmpty() || app.options.applicationId == BuildConfig.AI_APP_ID
    if (BuildConfig.AI_DEBUG_TOKEN.isNotEmpty() && callsGemini) {
        // phải ghi trước khi cài: SDK đọc token đã lưu ngay lúc tạo provider, không có mới tự sinh token của máy
        StorageHelper(app.applicationContext, app.persistenceKey).saveDebugSecret(BuildConfig.AI_DEBUG_TOKEN)
    }
    FirebaseAppCheck.getInstance(app).installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
}
