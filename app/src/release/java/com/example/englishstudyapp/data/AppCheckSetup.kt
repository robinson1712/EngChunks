package com.example.englishstudyapp.data

import com.google.firebase.Firebase
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory

/** App Check cho bản release: chỉ app thật của dự án mới gọi được AI. */
internal fun installAppCheck() = Firebase.appCheck.installAppCheckProviderFactory(PlayIntegrityAppCheckProviderFactory.getInstance())
