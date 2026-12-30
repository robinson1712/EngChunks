package com.example.studyheros.ui.speaking

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.ParcelFileDescriptor
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.LinkedBlockingQueue
import kotlin.concurrent.thread

/**
 * Thu micro một lần cho cả hai việc: lưu tệp WAV trong bộ nhớ tạm để người học nghe lại,
 * và đưa cùng luồng âm thanh đó cho bộ nhận dạng giọng nói (Android không cho hai bên cùng mở micro ổn định).
 * Mỗi lần thu mới thì ghi đè bản trước.
 */
class AnswerRecorder(context: Context, name: String = "answer.wav") {
    private val file = File(context.cacheDir, name)
    private var take: Take? = null
    private var player: MediaPlayer? = null

    val hasRecording get() = take?.capturing != true && file.length() > WAV_HEADER_SIZE

    /** Âm thanh thu được không ai đọc: bộ nhận dạng không hỗ trợ nhận luồng từ app. */
    val unread get() = take?.unread == true

    /** Bắt đầu thu; trả về đầu đọc âm thanh (PCM 16 bit, mono, [SAMPLE_RATE]) cho bộ nhận dạng, null nếu không mở được micro. */
    fun start(): ParcelFileDescriptor? {
        clear()
        return try { Take(file).also { take = it }.source } catch (e: Exception) { null }
    }

    /** Ngừng thu và lưu tệp; bộ nhận dạng đọc nốt phần còn lại rồi trả kết quả. Trả về true nếu có bản ghi để nghe lại. */
    fun stop(): Boolean {
        take?.stop()
        return hasRecording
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

    /** Kết thúc lượt nói: ngừng thu và đóng luồng đã đưa cho bộ nhận dạng, giữ lại tệp để nghe. */
    fun finish(): Boolean {
        take?.close()
        take = null
        return hasRecording
    }

    /** Bỏ bản ghi hiện tại (khi thu lại, sang câu mới hoặc rời màn hình), giải phóng micro/loa. */
    fun clear() {
        stopPlaying()
        finish()
        file.delete()
    }

    /** Một lượt thu: một luồng đọc micro và ghi tệp, một luồng chuyển âm thanh sang bộ nhận dạng (đọc chậm cũng không làm hụt bản ghi). */
    private class Take(file: File) {
        val source: ParcelFileDescriptor
        private val queue = LinkedBlockingQueue<ByteArray>()
        private val capture: Thread
        @Volatile var capturing = true
            private set

        val unread get() = queue.size > UNREAD_CHUNKS

        init {
            val mic = openMic()
            val (read, write) = ParcelFileDescriptor.createPipe()
            source = read
            capture = thread(name = "answer-capture") {
                try {
                    RandomAccessFile(file, "rw").use { out -> record(mic, out) }
                } catch (_: IOException) { // hết bộ nhớ: bỏ bản ghi
                    file.delete()
                } finally {
                    mic.release()
                    queue.put(END)
                }
            }
            thread(name = "answer-feed") {
                try {
                    ParcelFileDescriptor.AutoCloseOutputStream(write).use { out ->
                        while (true) { val chunk = queue.take(); if (chunk === END) break; out.write(chunk) }
                    }
                } catch (_: IOException) { // bộ nhận dạng đã đóng luồng
                }
            }
        }

        private fun record(mic: AudioRecord, out: RandomAccessFile) {
            out.setLength(0)
            out.write(ByteArray(WAV_HEADER_SIZE)) // chừa chỗ, điền khi biết độ dài
            val buffer = ByteArray(CHUNK_BYTES)
            var size = 0
            while (capturing) {
                val n = mic.read(buffer, 0, buffer.size)
                if (n <= 0) break
                out.write(buffer, 0, n)
                size += n
                queue.put(buffer.copyOf(n))
            }
            out.seek(0)
            out.write(wavHeader(size, SAMPLE_RATE))
        }

        fun stop() {
            capturing = false
            capture.join() // chờ tối đa một khối 50 ms
        }

        fun close() {
            stop()
            source.close()
        }
    }

    companion object {
        const val SAMPLE_RATE = 16_000
        private const val CHUNK_BYTES = SAMPLE_RATE * 2 / 20 // 50 ms
        private const val UNREAD_CHUNKS = 20 // tồn hơn 1 giây
        private val END = ByteArray(0)

        @SuppressLint("MissingPermission") // màn hình đã xin quyền; thiếu quyền thì mở micro lỗi và start() trả về null
        private fun openMic(): AudioRecord {
            val min = AudioRecord.getMinBufferSize(SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
            val mic = AudioRecord(
                MediaRecorder.AudioSource.VOICE_RECOGNITION, SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, maxOf(min, CHUNK_BYTES * 10),
            )
            try {
                mic.startRecording()
                check(mic.recordingState == AudioRecord.RECORDSTATE_RECORDING)
            } catch (e: IllegalStateException) {
                mic.release()
                throw e
            }
            return mic
        }
    }
}

internal const val WAV_HEADER_SIZE = 44

/** Phần đầu tệp WAV cho [dataSize] byte PCM 16 bit, mono. */
internal fun wavHeader(dataSize: Int, sampleRate: Int): ByteArray =
    ByteBuffer.allocate(WAV_HEADER_SIZE).order(ByteOrder.LITTLE_ENDIAN)
        .put("RIFF".toByteArray()).putInt(WAV_HEADER_SIZE - 8 + dataSize).put("WAVE".toByteArray())
        .put("fmt ".toByteArray()).putInt(16).putShort(1).putShort(1)
        .putInt(sampleRate).putInt(sampleRate * 2).putShort(2).putShort(16)
        .put("data".toByteArray()).putInt(dataSize)
        .array()
