package com.example.studyheros.ui.vocab

import com.example.studyheros.domain.FlashDeck

/** Nguồn thẻ của một phiên học (flashcard, nối từ, gõ chữ). */
sealed interface StudySource {
    /** Cụm của một chủ đề hoặc từ trong một bài học tự tạo. */
    data class Vocab(val deck: FlashDeck) : StudySource

    /** Bộ thẻ tự tạo. */
    data class Deck(val id: String) : StudySource
}
