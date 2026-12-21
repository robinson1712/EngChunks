package com.example.englishstudyapp.domain

/** Trình độ nói người học tự chọn. [strongSample]: xem bài mẫu nâng cao trước. */
enum class SpeakingLevel(val label: String, val hint: String, val strongSample: Boolean) {
    A2("A2 · khoảng IELTS 3.5–4.0", "Nói được câu ngắn về bản thân, hay phải dừng để tìm từ", false),
    B1("B1 · khoảng 4.5–5.0", "Kể được việc quen thuộc, câu còn đơn giản", false),
    B1_PLUS("B1+ / B2 · khoảng 5.5–6.0", "Nói được khá dài nhưng hay lặp từ và mắc lỗi ngữ pháp", true),
    B2_PLUS("B2+ · khoảng 6.5 trở lên", "Muốn nói tự nhiên và chính xác hơn", true),
}
