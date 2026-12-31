package com.example.studyheros.ui.chunks

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.studyheros.data.local.ScheduleStore
import com.example.studyheros.domain.Vocab
import com.example.studyheros.domain.model.Chunk
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Cho màn chọn cụm biết cụm nào tài khoản hiện tại đã học. */
class ChunkPickerViewModel(app: Application) : AndroidViewModel(app) {
    private val schedules = ScheduleStore(app)

    /** Id các cụm đã học trong [chunks]; phát lại khi tiến độ đổi (kể cả do đồng bộ). */
    fun learned(chunks: List<Chunk>): Flow<Set<String>> = schedules.observe().map { Vocab.learnedChunks(chunks, it.keys) }
}
