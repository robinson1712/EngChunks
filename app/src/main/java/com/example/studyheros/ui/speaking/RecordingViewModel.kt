package com.example.studyheros.ui.speaking

import android.app.Application
import android.os.ParcelFileDescriptor
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel

/**
 * Bản ghi âm của lượt nói gần nhất ở màn Luyện nói. Nằm trong ViewModel nên xoay màn hình vẫn phát tiếp và không mất bản ghi;
 * rời màn (xong bài, bỏ qua, quay lại) thì ViewModel bị huỷ và bản ghi được xoá.
 */
class RecordingViewModel(app: Application) : AndroidViewModel(app) {
    private val recorder = AnswerRecorder(app)

    var playing by mutableStateOf(false)
        private set
    /** Có bản ghi để nghe lại. */
    var has by mutableStateOf(recorder.hasRecording)
        private set
    /** Bộ nhận dạng không đọc âm thanh app đưa. */
    val unread get() = recorder.unread

    /** Bắt đầu thu; trả về luồng âm thanh cho bộ nhận dạng, null nếu không mở được micro. */
    fun start(): ParcelFileDescriptor? {
        playing = false; has = false
        return recorder.start()
    }

    /** Ngừng thu, chờ bộ nhận dạng trả kết quả. */
    fun stop() { has = recorder.stop() }

    /** Lượt nói đã xong (có kết quả hoặc lỗi). */
    fun finish() { has = recorder.finish() }

    fun play() { playing = recorder.play { playing = false } }

    fun stopPlaying() {
        recorder.stopPlaying()
        playing = false
    }

    /** Bỏ bản ghi hiện tại (khi sang câu mới). */
    fun clear() {
        recorder.clear()
        playing = false; has = false
    }

    override fun onCleared() = recorder.clear()
}
