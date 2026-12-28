package com.example.studyheros.ui.vocab

/** Nguồn thẻ của một phiên học (flashcard, nối từ, gõ chữ). */
sealed interface StudySource {
    /** Bộ từ có sẵn; [lesson] = null là học nhanh, ngược lại học trọn bài. */
    data class Vocab(val lesson: Int?) : StudySource

    /** Bộ thẻ tự tạo. */
    data class Deck(val id: String) : StudySource
}
