package com.example.studyheros.domain

import com.example.studyheros.domain.model.Chunk
import org.junit.Assert.assertEquals
import org.junit.Test

class LearnedChunksTest {
    private fun chunk(id: String) = Chunk(id, "topic", "text $id", "nghĩa $id", "câu $id")

    private val ownA = 1610612741 // 0x60000000 + 5
    private val ownB = 1610612742

    // AC-6
    @Test fun khong_co_cum_thi_khong_co_cum_da_hoc() {
        assertEquals(emptySet<String>(), Vocab.learnedChunks(emptyList(), setOf(VocabIds.ofChunk("w1"), ownA)))
    }

    // AC-6
    @Test fun chua_co_tien_do_thi_chua_cum_nao_da_hoc() {
        assertEquals(emptySet<String>(), Vocab.learnedChunks(listOf(chunk("w1"), chunk("$ownA")), emptySet()))
    }

    // AC-6
    @Test fun cum_chu_de_co_tien_do_thi_da_hoc() {
        val chunks = listOf(chunk("w1"), chunk("w2"), chunk("w3"))
        val practiced = setOf(VocabIds.ofChunk("w1"), VocabIds.ofChunk("w3"))
        assertEquals(setOf("w1", "w3"), Vocab.learnedChunks(chunks, practiced))
    }

    // AC-6
    @Test fun tu_tu_tao_co_tien_do_thi_da_hoc() {
        val chunks = listOf(chunk("$ownA"), chunk("$ownB"))
        assertEquals(setOf("$ownA"), Vocab.learnedChunks(chunks, setOf(ownA)))
    }

    // AC-6
    @Test fun id_la_tien_to_cua_id_khac_khong_bi_nham() {
        val chunks = listOf(chunk("w1"), chunk("w12"))
        assertEquals(setOf("w12"), Vocab.learnedChunks(chunks, setOf(VocabIds.ofChunk("w12"))))
        assertEquals(setOf("w1"), Vocab.learnedChunks(chunks, setOf(VocabIds.ofChunk("w1"))))
    }

    // AC-6
    @Test fun tien_do_cua_cum_khac_khong_anh_huong() {
        val practiced = setOf(VocabIds.ofChunk("khac"), ownB, 5)
        assertEquals(emptySet<String>(), Vocab.learnedChunks(listOf(chunk("w1"), chunk("$ownA")), practiced))
    }
}
