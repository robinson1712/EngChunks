package com.example.studyheros.ui.auth

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.example.studyheros.R
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.collectAsState
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import com.example.studyheros.domain.AuthForm
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.IconButton
import com.example.studyheros.ui.components.AppCard
import com.example.studyheros.ui.components.AppIcon
import com.example.studyheros.ui.components.AppSegmented
import com.example.studyheros.ui.components.Button3D
import com.example.studyheros.ui.components.FieldShape
import com.example.studyheros.ui.components.LoadingBox
import com.example.studyheros.ui.components.PrimaryButton
import com.example.studyheros.ui.components.appFieldColors

/*
 * MÀN: Đăng nhập (đăng nhập, đăng ký, quên mật khẩu hoặc học với tư cách khách)
 *
 * AI MỞ MÀN NÀY
 *  - Mở app khi chưa đăng nhập và chưa chọn chế độ khách: MainActivity (AuthRepository.isEntered = false).
 *  - Sau khi đăng xuất ở Hồ sơ: MainActivity vẽ lại màn này.
 *  - Riêng GoogleSignInButton còn nằm trong ProfileScreen.
 * Màn chỉ gọi AuthViewModel -> AuthRepository -> Firebase Authentication. Đăng nhập xong không cần điều hướng:
 * tài khoản đổi thì MainActivity tự thay bằng AppRoot.
 *
 * THAO TÁC TRÊN MÀN                  | CHẠY GÌ                          | KẾT QUẢ
 * "Đăng nhập" / "Đăng ký" (tab)      | đổi registering                  | Đổi form, xoá lỗi
 * Nút con mắt ở ô mật khẩu           | đổi showPassword                 | Hiện hoặc che mật khẩu
 * "Đăng nhập" (nút) hoặc phím Done   | submit -> vm.submitEmail         | Kiểm form rồi đăng nhập
 * "Tạo tài khoản" hoặc phím Done     | submit -> vm.submitEmail         | Kiểm form rồi đăng ký
 * "Quên mật khẩu?"                   | vm.resetDialogOpened             | Mở hộp thoại
 * "Gửi" (hộp thoại)                  | vm.sendPasswordReset             | Gửi email đặt lại mật khẩu
 * "Hủy", "Xong", chạm ngoài hộp      | onDismiss                        | Đóng hộp thoại
 * "Tiếp tục với Google"              | vm.signInWithGoogle              | Hiện hộp chọn tài khoản Google
 * "Học với tư cách khách"            | vm.continueAsGuest               | Vào app, không lưu lịch sử
 */
/** Nút đăng nhập Google (chữ mặc định "Tiếp tục với Google") + thông báo lỗi, dùng ở màn chào và ở Hồ sơ. */
@Composable
fun GoogleSignInButton(label: String = "Tiếp tục với Google", modifier: Modifier = Modifier, vm: AuthViewModel = viewModel()) {
    val context = LocalContext.current
    val state by vm.state.collectAsState()
    val busy = state.google.busy
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        // [Nút label: "Tiếp tục với Google" hoặc "Đăng nhập bằng Google"] -> vm.signInWithGoogle; đang gửi thì khoá
        // không dùng SecondaryButton vì logo Google phải giữ đủ bốn màu
        Button3D(
            { vm.signInWithGoogle(context) }, Modifier, enabled = !busy,
            face = MaterialTheme.colorScheme.surface, lip = MaterialTheme.colorScheme.outlineVariant, content = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            LoadingBox(busy) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Image(painterResource(R.drawable.ic_google), null, Modifier.size(20.dp))
                    Text(label, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                }
            }
        }
        state.google.error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center) }
    }
}

/** Màn chào: đăng nhập/đăng ký bằng email hoặc Google để lưu tiến độ, hoặc học ngay ở chế độ khách (không lưu lịch sử). */
@Composable
fun LoginScreen(modifier: Modifier = Modifier, vm: AuthViewModel = viewModel()) {
    Column(
        modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // logo nền trong suốt, viền đen: luôn đặt trên ô trắng để giao diện tối vẫn thấy rõ
        Box(Modifier.size(88.dp).clip(RoundedCornerShape(24.dp)).background(Color.White), contentAlignment = Alignment.Center) {
            // ảnh icon chừa lề rộng quanh logo nên vẽ lớn hơn ô, phần lề bị cắt
            Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.requiredSize(108.dp))
        }
        Text(stringResource(R.string.app_name), Modifier.padding(top = 16.dp), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Text("Học cụm từ tiếng Anh để nói tự nhiên hơn", Modifier.padding(top = 8.dp, bottom = 24.dp), textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
        EmailAuthForm(vm)
        Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            HorizontalDivider(Modifier.weight(1f))
            Text("hoặc", Modifier.padding(horizontal = 12.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            HorizontalDivider(Modifier.weight(1f))
        }
        GoogleSignInButton(vm = vm)
        Text(
            "Đăng nhập để lưu lịch sử học tập, lịch ôn và chuỗi streak.",
            Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        // [Nút "Học với tư cách khách"] -> vm.continueAsGuest
        TextButton(vm::continueAsGuest, Modifier.padding(top = 16.dp)) { Text("Học với tư cách khách") }
        Text(
            "Chế độ khách dùng được mọi bài học nhưng không lưu lịch sử và streak.",
            style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Form email: chuyển Đăng nhập ↔ Đăng ký, kiểm tra từng ô trước khi gửi, báo lỗi Firebase bằng tiếng Việt, quên mật khẩu. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EmailAuthForm(vm: AuthViewModel) {
    val state by vm.state.collectAsState()
    val busy = state.email.busy
    val focus = LocalFocusManager.current
    var registering by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }
    var submitted by remember { mutableStateOf(false) }
    var resetOpen by rememberSaveable { mutableStateOf(false) }
    val errors = if (registering) AuthForm.register(name, email, password, confirm) else AuthForm.signIn(email, password)
    // lỗi từng ô chỉ hiện sau lần bấm gửi đầu tiên, rồi cập nhật ngay khi gõ
    fun shown(e: String?) = e?.takeIf { submitted }

    // kiểm form ở máy trước, hợp lệ mới gọi Firebase
    fun submit() {
        submitted = true; vm.clearEmailError()
        if (!errors.ok) return
        focus.clearFocus()
        vm.submitEmail(registering, name, email, password)
    }

    // ô có nhãn nổi phải nằm trong thẻ: đặt thẳng lên nền trang thì nền trắng của ô bị khuyết một khấc quanh nhãn
    AppCard { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // [Tab "Đăng nhập" / "Đăng ký"] -> đổi registering, xoá lỗi cũ
        AppSegmented(
            listOf("Đăng nhập", "Đăng ký"), if (registering) 1 else 0,
            { registering = it == 1; submitted = false; vm.clearEmailError() },
            Modifier.padding(bottom = 8.dp),
        )
        if (registering) AuthField(name, { name = it }, "Tên hiển thị", shown(errors.name), KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next))
        AuthField(email, { email = it.trim() }, "Email", shown(errors.email), KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next))
        AuthField(
            // [Phím Done ở ô mật khẩu, khi đang đăng nhập] -> submit
            password, { password = it }, "Mật khẩu", shown(errors.password),
            KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = if (registering) ImeAction.Next else ImeAction.Done),
            password = !showPassword, onDone = ::submit,
            // [Nút con mắt] -> đổi showPassword
            trailing = {
                IconButton({ showPassword = !showPassword }) {
                    AppIcon(
                        if (showPassword) R.drawable.sym_visibility_off else R.drawable.sym_visibility,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        description = if (showPassword) "Ẩn mật khẩu" else "Hiện mật khẩu",
                    )
                }
            },
            hint = if (registering && !submitted) "Ít nhất ${AuthForm.MIN_PASSWORD} ký tự" else null,
        )
        if (registering) AuthField(
            // [Phím Done ở ô nhập lại mật khẩu] -> submit; ô này chỉ có khi đăng ký
            confirm, { confirm = it }, "Nhập lại mật khẩu", shown(errors.confirm),
            KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done), password = !showPassword, onDone = ::submit,
        )
        state.email.error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        // [Nút "Đăng nhập" / "Tạo tài khoản"] -> submit; đang gửi thì khoá
        PrimaryButton(if (registering) "Tạo tài khoản" else "Đăng nhập", ::submit, Modifier.padding(top = 8.dp), loading = busy)
        // [Nút "Quên mật khẩu?"] -> vm.resetDialogOpened, mở hộp thoại; chỉ có ở tab Đăng nhập
        if (!registering) TextButton({ vm.resetDialogOpened(); resetOpen = true }, Modifier.align(Alignment.End)) { Text("Quên mật khẩu?") }
    } }

    if (resetOpen) ResetPasswordDialog(vm, email, onDismiss = { resetOpen = false })
}

/** Gửi email đặt lại mật khẩu; báo đã gửi hoặc lỗi ngay trong hộp thoại. */
@Composable
private fun ResetPasswordDialog(vm: AuthViewModel, initialEmail: String, onDismiss: () -> Unit) {
    val state by vm.state.collectAsState()
    var email by rememberSaveable { mutableStateOf(initialEmail) }
    var submitted by rememberSaveable { mutableStateOf(false) }
    val busy = state.reset.busy
    val error = state.reset.error
    val sentTo = state.resetSentTo
    val fieldError = AuthForm.emailError(email).takeIf { submitted }
    AlertDialog(
        // [Chạm ngoài hộp hoặc nút back] -> đóng hộp thoại
        onDismissRequest = onDismiss,
        title = { Text("Quên mật khẩu") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (sentTo != null) Text("Đã gửi email đặt lại mật khẩu tới $sentTo. Mở email và bấm vào liên kết để đặt mật khẩu mới (xem cả thư mục Spam).")
                else {
                    Text("Nhập email đã đăng ký, app sẽ gửi liên kết đặt lại mật khẩu.", style = MaterialTheme.typography.bodyMedium)
                    AuthField(email, { email = it.trim() }, "Email", fieldError, KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Done))
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                }
            }
        },
        confirmButton = {
            // [Nút "Xong"] -> đóng; hiện khi đã gửi email
            if (sentTo != null) TextButton(onDismiss) { Text("Xong") }
            // [Nút "Gửi"] -> vm.sendPasswordReset; hiện khi chưa gửi, email sai định dạng thì chỉ báo lỗi
            else TextButton(enabled = !busy, onClick = {
                submitted = true
                if (AuthForm.emailError(email) != null) return@TextButton
                vm.sendPasswordReset(email)
            }) { Text(if (busy) "Đang gửi…" else "Gửi") }
        },
        // [Nút "Hủy"] -> đóng; hiện khi chưa gửi
        dismissButton = { if (sentTo == null) TextButton(onDismiss) { Text("Hủy") } },
    )
}

@Composable
private fun AuthField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    error: String?,
    keyboard: KeyboardOptions,
    password: Boolean = false,
    onDone: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    hint: String? = null,
) {
    val focus = LocalFocusManager.current
    OutlinedTextField(
        value, onChange, label = { Text(label) }, singleLine = true, isError = error != null,
        supportingText = (error ?: hint)?.let { { Text(it) } },
        visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = keyboard, trailingIcon = trailing,
        keyboardActions = KeyboardActions(onNext = { focus.moveFocus(FocusDirection.Down) }, onDone = { onDone?.invoke() ?: focus.clearFocus() }),
        modifier = Modifier.fillMaxWidth(), shape = FieldShape, colors = appFieldColors(),
    )
}
