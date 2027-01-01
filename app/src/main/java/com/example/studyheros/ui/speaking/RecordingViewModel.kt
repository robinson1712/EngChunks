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
// PHỤC VỤ MÀN: LessonSpeakingScreen
// GỌI: AnswerRecorder để thu và phát tệp WAV trong bộ nhớ tạm; không ghi database
// STATE: playing = đang phát lại, has = có bản ghi để nghe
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
    // Gọi khi: bấm micro (qua Listener.listen) | Đọc: micro | Ghi: tệp tạm, đè bản cũ
    fun start(): ParcelFileDescriptor? {
        playing = false; has = false
        return recorder.start()
    }

    /** Ngừng thu, chờ bộ nhận dạng trả kết quả. */
    // Gọi khi: bấm nút dừng hoặc người học ngừng nói | Ghi: đóng tệp ghi âm
    fun stop() { has = recorder.stop() }

    /** Lượt nói đã xong (có kết quả hoặc lỗi). */
    // Gọi khi: Listener nhận xong kết quả hoặc gặp lỗi | Ghi: không, giữ tệp để nghe lại
    fun finish() { has = recorder.finish() }

    // Gọi khi: bấm "Nghe lại" | Đọc: tệp ghi âm
    fun play() { playing = recorder.play { playing = false } }

    // Gọi khi: bấm "Dừng"
    fun stopPlaying() {
        recorder.stopPlaying()
        playing = false
    }

    /** Bỏ bản ghi hiện tại (khi sang câu mới). */
    // Gọi khi: sang câu mới, bắt đầu nói lại, hoặc nói lỗi mà không có tiếng | Ghi: xoá tệp ghi âm
    fun clear() {
        recorder.clear()
        playing = false; has = false
    }

    override fun onCleared() = recorder.clear()
}
