package com.example.studyheros.domain

/** Kiểm tra form đăng nhập/đăng ký bằng email trước khi gửi lên Firebase, và đổi mã lỗi Firebase sang câu tiếng Việt. */
object AuthForm {
    /** Firebase Authentication yêu cầu mật khẩu ít nhất 6 ký tự. */
    const val MIN_PASSWORD = 6
    const val MAX_NAME = 40

    private val EMAIL = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    data class Errors(val name: String? = null, val email: String? = null, val password: String? = null, val confirm: String? = null) {
        val ok get() = name == null && email == null && password == null && confirm == null
    }

    fun emailError(email: String): String? = when {
        email.isBlank() -> "Nhập email"
        !EMAIL.matches(email.trim()) -> "Email không đúng định dạng (ví dụ: ban@gmail.com)"
        else -> null
    }

    fun signIn(email: String, password: String) = Errors(
        email = emailError(email),
        password = if (password.isEmpty()) "Nhập mật khẩu" else null,
    )

    fun register(name: String, email: String, password: String, confirm: String) = Errors(
        name = when {
            name.isBlank() -> "Nhập tên hiển thị"
            name.trim().length > MAX_NAME -> "Tối đa $MAX_NAME ký tự"
            else -> null
        },
        email = emailError(email),
        password = when {
            password.isEmpty() -> "Nhập mật khẩu"
            password.length < MIN_PASSWORD -> "Mật khẩu cần ít nhất $MIN_PASSWORD ký tự"
            password.isBlank() -> "Mật khẩu không được chỉ có khoảng trắng"
            else -> null
        },
        confirm = when {
            confirm.isEmpty() -> "Nhập lại mật khẩu"
            confirm != password -> "Mật khẩu nhập lại không khớp"
            else -> null
        },
    )

    /** Câu báo lỗi theo mã lỗi của Firebase Authentication (FirebaseAuthException.errorCode). */
    fun message(code: String): String = when (code) {
        "ERROR_INVALID_EMAIL" -> "Email không đúng định dạng."
        // bật "Email enumeration protection" thì Firebase gộp sai mật khẩu và không có tài khoản thành INVALID_CREDENTIAL
        "ERROR_WRONG_PASSWORD", "ERROR_INVALID_CREDENTIAL", "ERROR_INVALID_LOGIN_CREDENTIALS" -> "Email hoặc mật khẩu không đúng."
        "ERROR_USER_NOT_FOUND" -> "Chưa có tài khoản với email này. Hãy chọn Đăng ký."
        "ERROR_EMAIL_ALREADY_IN_USE" -> "Email này đã được đăng ký. Hãy đăng nhập hoặc dùng Quên mật khẩu."
        "ERROR_WEAK_PASSWORD" -> "Mật khẩu quá yếu, cần ít nhất $MIN_PASSWORD ký tự."
        "ERROR_USER_DISABLED" -> "Tài khoản này đã bị khoá."
        "ERROR_TOO_MANY_REQUESTS" -> "Thử quá nhiều lần. Hãy đợi vài phút rồi thử lại."
        "ERROR_OPERATION_NOT_ALLOWED" -> "Ứng dụng chưa bật đăng nhập bằng email (Firebase Console → Authentication → Email/Password)."
        "ERROR_NETWORK_REQUEST_FAILED" -> "Không có kết nối mạng, hãy kiểm tra rồi thử lại."
        else -> "Không thực hiện được ($code), hãy thử lại."
    }
}
