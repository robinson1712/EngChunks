package com.example.studyheros.ui.chunks

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.studyheros.data.local.CardStore
import com.example.studyheros.data.repository.VocabProgressStore
import com.example.studyheros.domain.Notebook
import com.example.studyheros.domain.model.Chunk
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** Cho màn chọn cụm biết cụm nào tài khoản hiện tại đã học. */
class ChunkPickerViewModel(app: Application) : AndroidViewModel(app) {
    private val cards = CardStore(app)
    private val progress = VocabProgressStore(app)

    /** Id các cụm đã học trong [chunks]; phát lại khi sổ tay hoặc tiến độ Flash card đổi (kể cả do đồng bộ). */
    fun learned(chunks: List<Chunk>): Flow<Set<String>> = combine(cards.observe(), progress.observe()) { cards, progress ->
        Notebook.learnedChunks(chunks, cards.map { it.id }.toSet(), progress.keys)
    }
}
