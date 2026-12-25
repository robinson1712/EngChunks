package com.example.studyheros.data

import android.content.Context
import android.content.ContextWrapper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.studyheros.domain.Account
import com.google.android.gms.tasks.Task
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

/** Chưa có google-services.json hoặc chưa bật Google trong Firebase Authentication. */
class AuthNotConfigured : Exception()

/**
 * Đăng nhập Google qua Firebase. Đăng nhập là tuỳ chọn: người dùng có thể học ở chế độ khách;
 * chỉ tài khoản đã đăng nhập mới được lưu lịch sử học tập và streak (xem [AccountStorage]).
 */
object AuthRepository {
    /** Tài khoản hiện tại; Compose tự vẽ lại khi đổi. */
    var account by mutableStateOf(Account.GUEST)
        private set

    /** Người dùng đã chọn "học với tư cách khách" (nhớ lại để không hỏi đăng nhập mỗi lần mở app). */
    var guestChosen by mutableStateOf(false)
        private set

    /** Vào thẳng app khi đã đăng nhập hoặc đã chọn chế độ khách; ngược lại hiện màn đăng nhập. */
    val isEntered get() = !account.isGuest || guestChosen

    private var initialized = false

    @Synchronized
    fun ensureInit(context: Context) {
        if (initialized) return
        initialized = true
        val app = context.applicationContext
        AccountStorage.wipeGuestPrefs(app)
        guestChosen = app.getSharedPreferences("auth", Context.MODE_PRIVATE).getBoolean("guest", false)
        if (isConfigured(app)) {
            val auth = FirebaseAuth.getInstance()
            account = auth.currentUser.toAccount()
            auth.addAuthStateListener { account = it.currentUser.toAccount() }
        }
    }

    fun isConfigured(context: Context) = FirebaseApp.getApps(context).isNotEmpty() && webClientId(context) != null

    fun continueAsGuest(context: Context) {
        guestChosen = true
        context.applicationContext.getSharedPreferences("auth", Context.MODE_PRIVATE).edit().putBoolean("guest", true).apply()
    }

    suspend fun signInWithGoogle(context: Context): Result<Unit> = runCatching {
        val activity = context.findActivity() ?: error("Không tìm thấy màn hình hiện tại")
        ensureInit(activity)
        if (!isConfigured(activity)) throw AuthNotConfigured()
        val request = GetCredentialRequest.Builder().addCredentialOption(GetSignInWithGoogleOption.Builder(webClientId(activity)!!).build()).build()
        val credential = CredentialManager.create(activity).getCredential(activity, request).credential
        check(credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) { "Loại tài khoản không được hỗ trợ" }
        val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
        FirebaseAuth.getInstance().signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await()
        guestChosen = false
    }

    /** Đăng xuất rồi quay về màn đăng nhập; dữ liệu của tài khoản vẫn nằm trên máy cho lần đăng nhập sau. */
    fun signOut(context: Context) {
        context.applicationContext.getSharedPreferences("auth", Context.MODE_PRIVATE).edit().putBoolean("guest", false).apply()
        guestChosen = false
        if (isConfigured(context)) FirebaseAuth.getInstance().signOut()
        account = Account.GUEST
    }

    /** Câu báo lỗi tiếng Việt cho người học; null nếu chỉ là họ tự huỷ. */
    fun message(e: Throwable): String? = when (e) {
        is GetCredentialCancellationException -> null
        is AuthNotConfigured -> "Chưa cấu hình Firebase (thiếu google-services.json). Bạn vẫn có thể học ở chế độ khách."
        is NoCredentialException -> "Máy chưa có tài khoản Google nào. Hãy thêm tài khoản trong Cài đặt rồi thử lại."
        is FirebaseNetworkException -> "Không có kết nối mạng, hãy kiểm tra rồi thử lại."
        is GetCredentialException -> "Không đăng nhập được bằng Google, hãy thử lại."
        else -> "Đăng nhập thất bại: ${e.message ?: "lỗi không xác định"}"
    }

    // default_web_client_id do plugin google-services sinh ra từ google-services.json; tra theo tên để build được khi chưa có tệp.
    private fun webClientId(context: Context): String? {
        val id = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        return if (id == 0) null else context.getString(id).takeIf { it.isNotBlank() }
    }

    private fun FirebaseUser?.toAccount() = if (this == null) Account.GUEST else Account.signedIn(uid, displayName, email, photoUrl?.toString())

    private fun Context.findActivity(): android.app.Activity? {
        var c: Context? = this
        while (c is ContextWrapper) { if (c is android.app.Activity) return c; c = c.baseContext }
        return null
    }

    private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { cont.resume(it) }
        addOnFailureListener { cont.resumeWithException(it) }
        addOnCanceledListener { cont.cancel() }
    }
}
