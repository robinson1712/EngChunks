package com.example.englishstudyapp.data

import com.google.firebase.Firebase
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

/** App Check cho bản debug: chỉ app thật của dự án mới gọi được AI. */
internal fun installAppCheck() = Firebase.appCheck.installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
