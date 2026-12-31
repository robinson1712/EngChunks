package com.example.studyheros.data.remote

import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory

/** App Check bản phát hành: Play Integrity xác nhận đúng app thật của dự án mới gọi được AI. */
internal fun installAppCheck(app: FirebaseApp) =
    FirebaseAppCheck.getInstance(app).installAppCheckProviderFactory(PlayIntegrityAppCheckProviderFactory.getInstance())
