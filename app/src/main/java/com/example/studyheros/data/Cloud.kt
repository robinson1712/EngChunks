package com.example.studyheros.data

import android.content.Context
import android.util.Log
import com.example.studyheros.BuildConfig
import com.google.android.gms.tasks.Task
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Điểm vào Firestore duy nhất của app. Chưa có google-services.json thì trả về null (app chạy hoàn toàn trên máy).
 * Firestore trên Android tự bật bộ nhớ đệm offline: ghi khi mất mạng được xếp hàng và gửi lại khi có mạng.
 * Bản debug build với `-PfirestoreEmulator=host:port` thì nối Firestore Emulator thay vì project thật.
 */
object Cloud {
    private const val TAG = "Cloud"
    @Volatile private var db: FirebaseFirestore? = null

    fun available(context: Context) = FirebaseApp.getApps(context.applicationContext).isNotEmpty()

    fun firestore(context: Context): FirebaseFirestore? {
        if (!available(context)) return null
        db?.let { return it }
        return synchronized(this) {
            db ?: FirebaseFirestore.getInstance().also { f ->
                val emu = BuildConfig.FIRESTORE_EMULATOR
                if (emu.isNotBlank()) {
                    val host = emu.substringBefore(':')
                    val port = emu.substringAfter(':', "8080").toInt()
                    f.useEmulator(host, port)
                    Log.i(TAG, "Dùng Firestore Emulator $host:$port")
                }
                db = f
            }
        }
    }
}

/** Chờ một Task của Google Play services trong coroutine. */
suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { cont ->
    addOnSuccessListener { cont.resume(it) }
    addOnFailureListener { cont.resumeWithException(it) }
    addOnCanceledListener { cont.cancel() }
}
