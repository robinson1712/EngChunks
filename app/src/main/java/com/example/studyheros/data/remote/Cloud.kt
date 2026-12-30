package com.example.studyheros.data.remote

import android.content.Context
import android.util.Log
import com.example.studyheros.BuildConfig
import com.google.android.gms.tasks.Task
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Điểm vào Firestore duy nhất của app. Chưa có google-services.json thì trả về null (app chạy hoàn toàn trên máy).
 * Firestore trên Android tự bật bộ nhớ đệm offline: ghi khi mất mạng được xếp hàng và gửi lại khi có mạng.
 * Bản debug build với `-PfirestoreEmulator=host:port` thì nối Firestore Emulator thay vì project thật.
 */
object Cloud {
    /** Máy có mạng không (chưa chắc tới được máy chủ). */
    fun online(context: Context): Boolean =
        (context.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager).activeNetwork != null

    private const val TAG = "Cloud"
    private const val CACHE_BYTES = 100L * 1024 * 1024
    @Volatile private var db: FirebaseFirestore? = null

    fun available(context: Context) = FirebaseApp.getApps(context.applicationContext).isNotEmpty()

    private var appCheck = false

    /** Gọi một lần khi app mở (App Check phải cài trước lần gọi Firebase đầu tiên). */
    @Synchronized
    fun installAppCheckOnce(context: Context) {
        if (appCheck || !available(context)) return
        runCatching { installAppCheck() }.onFailure { Log.w(TAG, "Không cài được App Check", it) }
        appCheck = true
    }

    fun firestore(context: Context): FirebaseFirestore? {
        if (!available(context)) return null
        db?.let { return it }
        return synchronized(this) {
            db ?: FirebaseFirestore.getInstance().also { f ->
                // bộ nhớ đệm offline lưu trên đĩa (mặc định của Android), đặt rõ dung lượng 100 MB cho bài học đã tải
                f.firestoreSettings = FirebaseFirestoreSettings.Builder()
                    .setLocalCacheSettings(PersistentCacheSettings.newBuilder().setSizeBytes(CACHE_BYTES).build())
                    .build()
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
