package com.example.studyheros.ui.auth

import androidx.compose.ui.res.stringResource
import com.example.studyheros.R
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.clip
import com.example.studyheros.ui.components.ButtonShape
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.studyheros.data.repository.AuthRepository
import kotlinx.coroutines.launch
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
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import com.example.studyheros.domain.AuthForm

/** Nút "Đăng nhập Google" + thông báo lỗi, dùng ở màn chào và ở Hồ sơ. */
@Composable
fun GoogleSignInButton(label: String = "Tiếp tục với Google", modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Button(
            onClick = {
                busy = true; error = null
                scope.launch {
                    AuthRepository.signInWithGoogle(context).onFailure { error = AuthRepository.message(it) }
                    busy = false
                }
            },
            enabled = !busy, shape = ButtonShape, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        ) {
            if (busy) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
            else Text("G   $label", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleSmall)
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center) }
    }
}

/** Màn chào: đăng nhập/đăng ký bằng email hoặc Google để lưu tiến độ, hoặc học ngay ở chế độ khách (không lưu lịch sử). */
@Composable
fun LoginScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    Column(
        modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 28.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(72.dp).clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center,
        ) { Text("Aa", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onPrimary) }
        Text(stringResource(R.string.app_name), Modifier.padding(top = 16.dp), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
        Text("Học cụm từ tiếng Anh để nói tự nhiên hơn", Modifier.padding(top = 6.dp, bottom = 24.dp), textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
        EmailAuthForm()
        Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            HorizontalDivider(Modifier.weight(1f))
            Text("hoặc", Modifier.padding(horizontal = 12.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            HorizontalDivider(Modifier.weight(1f))
        }
        GoogleSignInButton()
        Text(
            "Đăng nhập để lưu lịch sử học tập, sổ tay và chuỗi streak.",
            Modifier.padding(top = 12.dp), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextButton({ AuthRepository.continueAsGuest(context) }, Modifier.padding(top = 12.dp)) { Text("Học với tư cách khách") }
        Text(
            "Chế độ khách dùng được mọi bài học nhưng không lưu lịch sử và streak.",
            style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Form email: chuyển Đăng nhập ↔ Đăng ký, kiểm tra từng ô trước khi gửi, báo lỗi Firebase bằng tiếng Việt, quên mật khẩu. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EmailAuthForm() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    var registering by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }
    var submitted by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var resetOpen by remember { mutableStateOf(false) }
    val errors = if (registering) AuthForm.register(name, email, password, confirm) else AuthForm.signIn(email, password)
    // lỗi từng ô chỉ hiện sau lần bấm gửi đầu tiên, rồi cập nhật ngay khi gõ
    fun shown(e: String?) = e?.takeIf { submitted }

    fun submit() {
        submitted = true; error = null
        if (!errors.ok) return
        focus.clearFocus()
        busy = true
        scope.launch {
            val r = if (registering) AuthRepository.register(context, name, email, password) else AuthRepository.signInWithEmail(context, email, password)
            r.onFailure { error = AuthRepository.message(it) }
            busy = false
        }
    }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
            listOf("Đăng nhập", "Đăng ký").forEachIndexed { i, label ->
                SegmentedButton(
                    selected = registering == (i == 1), onClick = { registering = i == 1; submitted = false; error = null },
                    shape = SegmentedButtonDefaults.itemShape(i, 2),
                ) { Text(label) }
            }
        }
        if (registering) AuthField(name, { name = it }, "Tên hiển thị", shown(errors.name), KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next))
        AuthField(email, { email = it.trim() }, "Email", shown(errors.email), KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next))
        AuthField(
            password, { password = it }, "Mật khẩu", shown(errors.password),
            KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = if (registering) ImeAction.Next else ImeAction.Done),
            password = !showPassword, onDone = ::submit,
            trailing = { TextButton({ showPassword = !showPassword }) { Text(if (showPassword) "Ẩn" else "Hiện") } },
            hint = if (registering && !submitted) "Ít nhất ${AuthForm.MIN_PASSWORD} ký tự" else null,
        )
        if (registering) AuthField(
            confirm, { confirm = it }, "Nhập lại mật khẩu", shown(errors.confirm),
            KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done), password = !showPassword, onDone = ::submit,
        )
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        Button(::submit, enabled = !busy, shape = ButtonShape, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(top = 4.dp)) {
            if (busy) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
            else Text(if (registering) "Tạo tài khoản" else "Đăng nhập", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleSmall)
        }
        if (!registering) TextButton({ resetOpen = true }, Modifier.align(Alignment.End)) { Text("Quên mật khẩu?") }
    }

    if (resetOpen) ResetPasswordDialog(email, onDismiss = { resetOpen = false })
}

/** Gửi email đặt lại mật khẩu; báo đã gửi hoặc lỗi ngay trong hộp thoại. */
@Composable
private fun ResetPasswordDialog(initialEmail: String, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var email by remember { mutableStateOf(initialEmail) }
    var submitted by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var sentTo by remember { mutableStateOf<String?>(null) }
    val fieldError = AuthForm.emailError(email).takeIf { submitted }
    AlertDialog(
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
            if (sentTo != null) TextButton(onDismiss) { Text("Xong") }
            else TextButton(enabled = !busy, onClick = {
                submitted = true; error = null
                if (AuthForm.emailError(email) != null) return@TextButton
                busy = true
                scope.launch {
                    AuthRepository.sendPasswordReset(context, email).onSuccess { sentTo = email }.onFailure { error = AuthRepository.message(it) }
                    busy = false
                }
            }) { Text(if (busy) "Đang gửi…" else "Gửi") }
        },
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
        modifier = Modifier.fillMaxWidth(),
    )
}
