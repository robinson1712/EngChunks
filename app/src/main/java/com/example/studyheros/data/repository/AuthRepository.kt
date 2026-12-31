package com.example.studyheros.data.repository

import com.example.studyheros.data.remote.await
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
import kotlinx.coroutines.launch

import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.UserProfileChangeRequest
import com.example.studyheros.domain.AuthForm
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.example.studyheros.core.AppScope
import com.example.studyheros.data.local.AccountStorage

/** Chưa có google-services.json hoặc chưa bật Google trong Firebase Authentication. */
class AuthNotConfigured : Exception()

/**
 * Đăng nhập Google hoặc email/mật khẩu qua Firebase Authentication. Đăng nhập là tuỳ chọn: người dùng có thể học ở chế độ khách;
 * chỉ tài khoản đã đăng nhập mới được lưu lịch sử học tập và streak (xem [AccountStorage]).
 */
// AI GỌI: MainActivity và AppStartup (khởi tạo, chọn màn đầu), AuthViewModel (đăng nhập, đăng ký, khách), ProfileViewModel (đăng xuất);
//         AccountStorage, UserStatsRepository, UserSync, AppViewModel, HomeViewModel, LeaderboardViewModel (đọc account)
// ĐỌC/GHI: Firebase Authentication, SharedPreferences "auth" (cờ guest); tài khoản đổi thì báo UserRepository
// LUẬT DÙNG (domain): Account (tài khoản hoặc khách), AuthForm (đổi mã lỗi sang tiếng Việt)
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

    // đọc tài khoản đang đăng nhập và nghe thay đổi; gọi nhiều lần chỉ chạy một lần
    @Synchronized
    fun ensureInit(context: Context) {
        if (initialized) return
        initialized = true
        val app = context.applicationContext
        guestChosen = app.getSharedPreferences("auth", Context.MODE_PRIVATE).getBoolean("guest", false)
        if (isConfigured(app)) {
            val auth = FirebaseAuth.getInstance()
            account = auth.currentUser.toAccount()
            UserRepository.onAccountChanged(app, account)
            auth.addAuthStateListener {
                account = it.currentUser.toAccount()
                UserRepository.onAccountChanged(app, account)
            }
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

    /** Đăng nhập bằng email + mật khẩu đã đăng ký. */
    suspend fun signInWithEmail(context: Context, email: String, password: String): Result<Unit> = runCatching {
        requireConfigured(context)
        FirebaseAuth.getInstance().signInWithEmailAndPassword(email.trim(), password).await()
        guestChosen = false
    }

    /** Tạo tài khoản email, đặt tên hiển thị và gửi email xác minh (không bắt buộc xác minh mới được học). */
    suspend fun register(context: Context, name: String, email: String, password: String): Result<Unit> = runCatching {
        requireConfigured(context)
        val auth = FirebaseAuth.getInstance()
        val user = auth.createUserWithEmailAndPassword(email.trim(), password).await().user ?: error("Không tạo được tài khoản")
        user.updateProfile(UserProfileChangeRequest.Builder().setDisplayName(name.trim()).build()).await()
        // đổi tên không làm AuthStateListener chạy lại, nên cập nhật tài khoản bằng tay
        account = user.toAccount().copy(displayName = name.trim())
        // hồ sơ Firestore có thể đã tạo với tên tạm (phần trước @ của email) trước khi đổi tên: ghi lại tên thật
        // chạy nền: lệnh ghi Firestore chỉ xong khi máy chủ xác nhận, không bắt màn đăng ký phải chờ
        val app = context.applicationContext
        val acc = account
        AppScope.launch { UserRepository.ensureProfile(app, acc) }
        runCatching { user.sendEmailVerification().await() }
        guestChosen = false
    }

    /** Gửi email đặt lại mật khẩu (tiếng Việt). */
    suspend fun sendPasswordReset(context: Context, email: String): Result<Unit> = runCatching {
        requireConfigured(context)
        FirebaseAuth.getInstance().sendPasswordResetEmail(email.trim()).await()
    }

    private fun requireConfigured(context: Context) {
        ensureInit(context)
        if (!isConfigured(context.applicationContext)) throw AuthNotConfigured()
        FirebaseAuth.getInstance().setLanguageCode("vi")
    }

    /** Đăng xuất rồi quay về màn đăng nhập; dữ liệu của tài khoản vẫn nằm trên máy cho lần đăng nhập sau. */
    fun signOut(context: Context) {
        context.applicationContext.getSharedPreferences("auth", Context.MODE_PRIVATE).edit().putBoolean("guest", false).apply()
        guestChosen = false
        if (isConfigured(context)) FirebaseAuth.getInstance().signOut()
        account = Account.GUEST
        UserRepository.onAccountChanged(context, account)
    }

    /** Câu báo lỗi tiếng Việt cho người học; null nếu chỉ là họ tự huỷ. */
    fun message(e: Throwable): String? = when (e) {
        is GetCredentialCancellationException -> null
        is AuthNotConfigured -> "Chưa cấu hình Firebase (thiếu google-services.json). Bạn vẫn có thể học ở chế độ khách."
        is NoCredentialException -> "Máy chưa có tài khoản Google nào. Hãy thêm tài khoản trong Cài đặt rồi thử lại."
        is FirebaseNetworkException -> "Không có kết nối mạng, hãy kiểm tra rồi thử lại."
        is FirebaseAuthException -> AuthForm.message(e.errorCode)
        is FirebaseTooManyRequestsException -> AuthForm.message("ERROR_TOO_MANY_REQUESTS")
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

}
