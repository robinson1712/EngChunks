package com.example.studyheros.ui.chunks

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.studyheros.data.local.ScheduleStore
import com.example.studyheros.domain.Vocab
import com.example.studyheros.domain.model.Chunk
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Cho màn chọn cụm biết cụm nào tài khoản hiện tại đã học. */
// PHỤC VỤ MÀN: LessonChunkPickerScreen
// GỌI: ScheduleStore để đọc bảng vocab_progress (cụm nào đã học); không ghi gì
// STATE: không giữ state riêng, màn thu trực tiếp Flow của learned
class LessonChunkPickerViewModel(app: Application) : AndroidViewModel(app) {
    private val schedules = ScheduleStore(app)

    /** Id các cụm đã học trong [chunks]; phát lại khi tiến độ đổi (kể cả do đồng bộ). */
    // Gọi khi: mở màn Chọn cụm (hiện nhãn "✓ Đã học") | Đọc: ScheduleStore, bảng vocab_progress | Ghi: không
    fun learned(chunks: List<Chunk>): Flow<Set<String>> = schedules.observe().map { Vocab.learnedChunks(chunks, it.keys) }
}
