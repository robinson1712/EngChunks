package com.example.studyheros.ui.speaking

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import java.io.File

/**
 * Ghi âm câu trả lời ra tệp (AAC trong bộ nhớ tạm của app) và phát lại để người học tự nghe phát âm của mình.
 * Mỗi lần ghi mới thì ghi đè bản trước.
 */
class AnswerRecorder(private val context: Context, name: String = "answer.m4a") {
    val file = File(context.cacheDir, name)
    private var recorder: MediaRecorder? = null
    private var player: MediaPlayer? = null

    val hasRecording get() = recorder == null && file.exists() && file.length() > 0

    /** Bắt đầu ghi; trả về false nếu micro đang bận hoặc không ghi được. */
    fun start(): Boolean {
        stopPlaying()
        release()
        file.delete()
        val r = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context) else @Suppress("DEPRECATION") MediaRecorder()
        return try {
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setAudioSamplingRate(44_100)
            r.setAudioEncodingBitRate(96_000)
            r.setOutputFile(file.absolutePath)
            r.prepare()
            r.start()
            recorder = r
            true
        } catch (e: Exception) {
            r.release()
            file.delete()
            false
        }
    }

    /** Dừng ghi; trả về true nếu có bản ghi dùng được. */
    fun stop(): Boolean {
        val r = recorder ?: return hasRecording
        recorder = null
        val ok = try { r.stop(); true } catch (e: RuntimeException) { false } // dừng quá sớm: chưa có dữ liệu
        r.release()
        if (!ok) file.delete()
        return ok && hasRecording
    }

    /** Phát bản ghi; [onEnd] được gọi khi phát xong hoặc lỗi. */
    fun play(onEnd: () -> Unit): Boolean {
        if (!hasRecording) return false
        stopPlaying()
        return try {
            player = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                setOnCompletionListener { stopPlaying(); onEnd() }
                setOnErrorListener { _, _, _ -> stopPlaying(); onEnd(); true }
                prepare()
                start()
            }
            true
        } catch (e: Exception) {
            stopPlaying()
            false
        }
    }

    fun stopPlaying() {
        player?.runCatching { stop() }
        player?.release()
        player = null
    }

    private fun release() {
        recorder?.runCatching { stop() }
        recorder?.release()
        recorder = null
    }

    /** Bỏ bản ghi hiện tại (khi sang câu mới). */
    fun clear() {
        close()
        file.delete()
    }

    /** Giải phóng micro/loa khi rời màn hình. */
    fun close() {
        stopPlaying()
        release()
    }
}
