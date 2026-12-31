package com.example.studyheros.data.remote

import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

/**
 * App Check bản debug: in "debug token" ra Logcat (thẻ DebugAppCheckProvider) lần đầu chạy;
 * thêm token đó trong Firebase Console > App Check > Manage debug tokens thì máy này mới gọi được AI.
 *
 * SDK lưu token riêng cho từng FirebaseApp nên có project riêng cho Gemini thì Logcat in hai token; mỗi token đăng ký ở đúng
 * project ghi trong đường dẫn Console in kèm nó.
 */
internal fun installAppCheck(app: FirebaseApp) =
    FirebaseAppCheck.getInstance(app).installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
