package com.example.studyheros.ui.profile

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDialog
import androidx.compose.material3.TimePickerDialogDefaults
import androidx.compose.material3.TimePickerDisplayMode
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.example.studyheros.domain.LockScreenVocab
import com.example.studyheros.domain.ReminderTime
import com.example.studyheros.ui.components.FieldShape
import com.example.studyheros.ui.components.appFieldColors

/*
 * HỘP THOẠI CỦA HỒ SƠ: chọn giờ nhắc (ProfileScreen mở) và nhập số phút đổi từ (LockVocabRows mở)
 * Hộp thoại không tự lưu: chỉ báo giá trị ra ngoài qua onSave.
 *
 * THAO TÁC                          | CHẠY GÌ            | KẾT QUẢ
 * Nút bàn phím / đồng hồ            | typing = !typing   | Đổi giữa mặt đồng hồ và gõ số (màn đủ cao)
 * "Lưu" ở "Giờ nhắc"                | onSave             | Trả giờ mới (phút trong ngày)
 * "Lưu" hoặc phím Done ở số phút    | onSave             | Trả số phút, chỉ khi hợp lệ
 * "Huỷ", Back, chạm ra ngoài        | onDismiss          | Đóng, không đổi gì
 */

/** Hộp thoại chọn giờ nhắc dạng 24 giờ, điền sẵn [minutes] (phút trong ngày). "Lưu" gọi [onSave] với giờ mới; "Huỷ", Back, chạm ra ngoài gọi [onDismiss]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderTimeDialog(minutes: Int, onSave: (Int) -> Unit, onDismiss: () -> Unit) {
    val state = rememberTimePickerState(initialHour = minutes / 60, initialMinute = minutes % 60, is24Hour = true)
    // mở ra là gõ số: chạm trên mặt đồng hồ chỉ chọn được bội số của 5 phút, muốn phút lẻ phải kéo kim
    var typing by rememberSaveable { mutableStateOf(true) }
    // màn thấp không đủ chỗ cho mặt đồng hồ, để nguyên thì mất nút
    val screenHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
    val tall = screenHeight >= TimePickerDialogDefaults.MinHeightForTimePicker
    val mode = if (tall && !typing) TimePickerDisplayMode.Picker else TimePickerDisplayMode.Input
    TimePickerDialog(
        // [Back hoặc chạm ra ngoài] -> onDismiss
        onDismissRequest = onDismiss,
        title = { Text("Giờ nhắc", Modifier.padding(bottom = 20.dp)) },
        // [Nút "Lưu"] -> onSave
        confirmButton = { TextButton({ onSave(ReminderTime.of(state.hour, state.minute)) }) { Text("Lưu") } },
        // [Nút "Huỷ"] -> onDismiss
        dismissButton = { TextButton(onDismiss) { Text("Huỷ") } },
        // [Nút bàn phím / đồng hồ] -> đổi cách chọn giờ; chỉ hiện khi màn đủ cao
        modeToggleButton = if (tall) {
            { TimePickerDialogDefaults.DisplayModeToggle(onDisplayModeChange = { typing = !typing }, displayMode = mode) }
        } else null,
    ) {
        if (mode == TimePickerDisplayMode.Picker) TimePicker(state) else TimeInput(state)
    }
}

/** Hộp thoại nhập chu kỳ đổi từ bằng số phút, điền sẵn [minutes]. Số không hợp lệ thì khoá nút "Lưu". */
@Composable
fun IntervalDialog(minutes: Int, onSave: (Int) -> Unit, onDismiss: () -> Unit) {
    var input by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf("$minutes".let { TextFieldValue(it, TextRange(it.length)) })
    }
    val value = LockScreenVocab.parseInterval(input.text)
    val focus = remember { FocusRequester() }
    AlertDialog(
        // [Back hoặc chạm ra ngoài] -> onDismiss
        onDismissRequest = onDismiss,
        title = { Text("Đổi từ sau mỗi") },
        text = {
            // cuộn được để bàn phím ở màn xoay ngang không che mất ô nhập
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = input,
                    // có ký tự lạ thì bỏ cả lần dán: lọc bớt sẽ biến "1.5" thành 15
                    onValueChange = { new -> if (new.text.length <= 4 && new.text.all { it in '0'..'9' }) input = new },
                    modifier = Modifier.focusRequester(focus),
                    singleLine = true, shape = FieldShape, colors = appFieldColors(),
                    suffix = { Text("phút") },
                    supportingText = {
                        Text("Từ ${LockScreenVocab.MIN_INTERVAL} đến ${LockScreenVocab.MAX_INTERVAL} phút (${LockScreenVocab.MAX_INTERVAL / 60} giờ)")
                    },
                    isError = input.text.isNotEmpty() && value == null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    // [Phím Done] -> onSave khi số hợp lệ
                    keyboardActions = KeyboardActions(onDone = { value?.let(onSave) }),
                )
                LaunchedEffect(Unit) { focus.requestFocus() }
            }
        },
        // [Nút "Lưu"] -> onSave; khoá khi số không hợp lệ
        confirmButton = { TextButton(enabled = value != null, onClick = { value?.let(onSave) }) { Text("Lưu") } },
        // [Nút "Huỷ"] -> onDismiss
        dismissButton = { TextButton(onDismiss) { Text("Huỷ") } },
    )
}
