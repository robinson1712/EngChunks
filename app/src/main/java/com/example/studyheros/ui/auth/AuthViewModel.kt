package com.example.studyheros.ui.auth

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyheros.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Trạng thái một thao tác đăng nhập: đang gửi và lỗi (tiếng Việt) nếu có. */
data class AuthAction(val busy: Boolean = false, val error: String? = null)

data class AuthUiState(
    val google: AuthAction = AuthAction(),
    val email: AuthAction = AuthAction(),
    val reset: AuthAction = AuthAction(),
    /** Email đã gửi liên kết đặt lại mật khẩu; null khi chưa gửi. */
    val resetSentTo: String? = null,
)

/** Đăng nhập Google/email, đăng ký, quên mật khẩu và vào chế độ khách; giữ trạng thái qua xoay màn hình. */
// PHỤC VỤ MÀN: LoginScreen, và nút Google trong ProfileScreen (GoogleSignInButton)
// GỌI: AuthRepository để đăng nhập, đăng ký, gửi email đặt lại mật khẩu, chọn chế độ khách
// STATE: google, email, reset là trạng thái đang gửi và lỗi của từng thao tác; resetSentTo là email đã gửi liên kết
class AuthViewModel(app: Application) : AndroidViewModel(app) {
    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    /** [activity]: Credential Manager cần context của Activity để hiện hộp chọn tài khoản Google. */
    // Gọi khi: nút "Tiếp tục với Google" (Hồ sơ: "Đăng nhập bằng Google") | Ghi: phiên đăng nhập Firebase
    fun signInWithGoogle(activity: Context) {
        if (_state.value.google.busy) return
        _state.update { it.copy(google = AuthAction(busy = true)) }
        viewModelScope.launch {
            val r = AuthRepository.signInWithGoogle(activity)
            _state.update { it.copy(google = AuthAction(error = r.exceptionOrNull()?.let(AuthRepository::message))) }
        }
    }

    // Gọi khi: nút "Đăng nhập" hoặc "Tạo tài khoản" sau khi form hợp lệ | Ghi: phiên đăng nhập Firebase; đăng ký thì thêm hồ sơ users/{uid}
    fun submitEmail(registering: Boolean, name: String, email: String, password: String) {
        if (_state.value.email.busy) return
        _state.update { it.copy(email = AuthAction(busy = true)) }
        viewModelScope.launch {
            val app = getApplication<Application>()
            val r = if (registering) AuthRepository.register(app, name, email, password) else AuthRepository.signInWithEmail(app, email, password)
            _state.update { it.copy(email = AuthAction(error = r.exceptionOrNull()?.let(AuthRepository::message))) }
        }
    }

    // Gọi khi: bấm nút gửi form hoặc đổi tab Đăng nhập / Đăng ký | Ghi: chỉ xoá lỗi trên màn
    fun clearEmailError() = _state.update { it.copy(email = it.email.copy(error = null)) }

    /** Mở lại hộp thoại quên mật khẩu thì bắt đầu từ đầu. */
    // Gọi khi: bấm "Quên mật khẩu?" | Ghi: chỉ trạng thái trên màn
    fun resetDialogOpened() = _state.update { it.copy(reset = AuthAction(), resetSentTo = null) }

    // Gọi khi: nút "Gửi" trong hộp thoại quên mật khẩu | Ghi: không ghi trên máy, Firebase gửi email
    fun sendPasswordReset(email: String) {
        if (_state.value.reset.busy) return
        _state.update { it.copy(reset = AuthAction(busy = true)) }
        viewModelScope.launch {
            val r = AuthRepository.sendPasswordReset(getApplication(), email)
            _state.update {
                it.copy(reset = AuthAction(error = r.exceptionOrNull()?.let(AuthRepository::message)), resetSentTo = if (r.isSuccess) email else null)
            }
        }
    }

    // Gọi khi: nút "Học với tư cách khách" | Ghi: cờ guest trong SharedPreferences "auth"
    fun continueAsGuest() = AuthRepository.continueAsGuest(getApplication())
}
