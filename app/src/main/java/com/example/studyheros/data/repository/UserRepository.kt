package com.example.studyheros.data.repository

import com.example.studyheros.data.remote.await
import android.content.Context
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.studyheros.domain.Account
import com.example.studyheros.domain.UserProfile
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.launch
import com.example.studyheros.core.AppScope
import com.example.studyheros.data.remote.Cloud
import com.example.studyheros.data.sync.UserSync

/**
 * Hồ sơ `users/{uid}` trên Firestore: tạo khi đăng nhập lần đầu, cập nhật tên/ảnh mỗi lần đăng nhập.
 * Firestore chưa bật hoặc lỗi thì app vẫn chạy bình thường, dữ liệu lưu trên máy.
 */
// AI GỌI: AuthRepository (tài khoản đổi, đăng ký), UserSync (tạo hồ sơ, đổi lỗi sang câu báo), ContentSync (câu báo lỗi),
//         ProfileViewModel (cloudError)
// ĐỌC/GHI: Firestore users/{uid}; không ghi database trên máy
// LUẬT DÙNG (domain): UserProfile (các trường của hồ sơ)
object UserRepository {
    private const val TAG = "UserRepository"

    /** Lỗi gần nhất khi nói chuyện với Firestore (để Hồ sơ báo "chưa kết nối máy chủ"); null = ổn. */
    var cloudError by mutableStateOf<String?>(null)
        private set

    /** Hồ sơ đã được máy chủ xác nhận trong lần mở app này. */
    var profileSynced by mutableStateOf(false)
        private set

    private var uid: String? = null

    /** Gọi mỗi khi tài khoản Firebase đổi (đăng nhập, đăng xuất, mở app). */
    @Synchronized
    fun onAccountChanged(context: Context, account: Account) {
        val app = context.applicationContext
        if (account.uid == uid) return
        uid = account.uid
        profileSynced = false
        cloudError = null
        if (account.uid == null) return
        // có hồ sơ rồi thì đồng bộ dữ liệu học tập ngay (đăng nhập trên máy mới sẽ nhận lại lịch ôn, XP...)
        AppScope.launch { if (ensureProfile(app, account).isSuccess) UserSync.request(app, 0) }
    }

    /** Tạo hồ sơ nếu chưa có, không thì cập nhật thông tin đăng nhập (chờ máy chủ xác nhận). */
    suspend fun ensureProfile(context: Context, account: Account): Result<Unit> = runCatching {
        val uid = account.uid ?: return@runCatching
        val db = Cloud.firestore(context) ?: return@runCatching
        val ref = db.collection("users").document(uid)
        val now = System.currentTimeMillis()
        val snap = ref.get().await()
        if (snap.exists()) ref.set(UserProfile.loginUpdate(account, FieldValue.serverTimestamp(), now), SetOptions.merge()).await()
        else ref.set(UserProfile.newProfile(account, FieldValue.serverTimestamp(), now)).await()
        cloudError = null
        profileSynced = true
    }.onFailure { report(it) }

    private fun report(e: Throwable) {
        Log.w(TAG, "Firestore lỗi", e)
        cloudError = message(e)
    }

    fun message(e: Throwable): String = when ((e as? FirebaseFirestoreException)?.code) {
        FirebaseFirestoreException.Code.UNAVAILABLE -> "Chưa kết nối được máy chủ, dữ liệu vẫn lưu trên máy."
        FirebaseFirestoreException.Code.PERMISSION_DENIED -> "Máy chủ từ chối truy cập (kiểm tra Firestore và Security Rules)."
        FirebaseFirestoreException.Code.NOT_FOUND -> "Chưa bật Firestore cho dự án Firebase."
        else -> "Không đồng bộ được với máy chủ: ${e.message ?: "lỗi không xác định"}"
    }
}
