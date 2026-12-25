package com.example.studyheros.data.remote

import com.google.firebase.Firebase
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

/**
 * App Check bản debug: in "debug token" ra Logcat (thẻ DebugAppCheckProvider) lần đầu chạy;
 * thêm token đó trong Firebase Console > App Check > Manage debug tokens thì máy này mới gọi được AI.
 */
internal fun installAppCheck() = Firebase.appCheck.installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
