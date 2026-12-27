package com.example.studyheros.ui.speaking

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel

/**
 * Bản ghi âm của màn Luyện nói. Nằm trong ViewModel nên xoay màn hình vẫn ghi/phát tiếp và không mất bản ghi;
 * rời màn (xong bài, bỏ qua, quay lại) thì ViewModel bị huỷ và bản ghi được xoá.
 */
class RecordingViewModel(app: Application) : AndroidViewModel(app) {
    private val recorder = AnswerRecorder(app)

    var recording by mutableStateOf(false)
        private set
    var playing by mutableStateOf(false)
        private set
    /** Có bản ghi để nghe lại. */
    var has by mutableStateOf(recorder.hasRecording)
        private set

    /** Bắt đầu ghi; trả về false nếu không ghi được. */
    fun start(): Boolean {
        recording = recorder.start()
        has = false
        return recording
    }

    /** Dừng ghi; trả về false nếu bản ghi quá ngắn. */
    fun stop(): Boolean {
        has = recorder.stop()
        recording = false
        return has
    }

    fun play() { playing = recorder.play { playing = false } }

    fun stopPlaying() {
        recorder.stopPlaying()
        playing = false
    }

    /** Bỏ bản ghi hiện tại (khi sang câu mới). */
    fun clear() {
        recorder.clear()
        recording = false; playing = false; has = false
    }

    override fun onCleared() = recorder.clear()
}
