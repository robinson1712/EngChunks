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
class AuthViewModel(app: Application) : AndroidViewModel(app) {
    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    /** [activity]: Credential Manager cần context của Activity để hiện hộp chọn tài khoản Google. */
    fun signInWithGoogle(activity: Context) {
        if (_state.value.google.busy) return
        _state.update { it.copy(google = AuthAction(busy = true)) }
        viewModelScope.launch {
            val r = AuthRepository.signInWithGoogle(activity)
            _state.update { it.copy(google = AuthAction(error = r.exceptionOrNull()?.let(AuthRepository::message))) }
        }
    }

    fun submitEmail(registering: Boolean, name: String, email: String, password: String) {
        if (_state.value.email.busy) return
        _state.update { it.copy(email = AuthAction(busy = true)) }
        viewModelScope.launch {
            val app = getApplication<Application>()
            val r = if (registering) AuthRepository.register(app, name, email, password) else AuthRepository.signInWithEmail(app, email, password)
            _state.update { it.copy(email = AuthAction(error = r.exceptionOrNull()?.let(AuthRepository::message))) }
        }
    }

    fun clearEmailError() = _state.update { it.copy(email = it.email.copy(error = null)) }

    /** Mở lại hộp thoại quên mật khẩu thì bắt đầu từ đầu. */
    fun resetDialogOpened() = _state.update { it.copy(reset = AuthAction(), resetSentTo = null) }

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

    fun continueAsGuest() = AuthRepository.continueAsGuest(getApplication())
}
