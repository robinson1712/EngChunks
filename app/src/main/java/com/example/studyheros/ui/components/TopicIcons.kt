package com.example.studyheros.ui.components

import androidx.annotation.DrawableRes
import com.example.studyheros.R

/**
 * Biểu tượng vẽ thay cho emoji của chủ đề; null nếu emoji không có trong bảng (admin tự nhập).
 * Chủ đề vẫn lưu emoji trong database và Firestore, chỉ đổi lúc vẽ. Bỏ qua ký tự biến thể U+FE0F và khoảng trắng hai đầu.
 *
 * 💼 sym_work · 🏡 sym_cottage · 🎧 sym_headphones · 👨‍👩‍👧 sym_family_restroom · ✈ sym_flight · 🍜 sym_restaurant ·
 * 💪 sym_fitness_center · 📱 sym_smartphone · 🛍 sym_shopping_bag · 🌦 sym_partly_cloudy_day · 📘 sym_menu_book · 📝 sym_edit_note
 */
@DrawableRes
fun topicIcon(emoji: String): Int? = TopicIcons[emoji.replace("\uFE0F", "").trim()]

private val TopicIcons = mapOf(
    "💼" to R.drawable.sym_work,
    "🏡" to R.drawable.sym_cottage,
    "🎧" to R.drawable.sym_headphones,
    "👨‍👩‍👧" to R.drawable.sym_family_restroom,
    "✈" to R.drawable.sym_flight,
    "🍜" to R.drawable.sym_restaurant,
    "💪" to R.drawable.sym_fitness_center,
    "📱" to R.drawable.sym_smartphone,
    "🛍" to R.drawable.sym_shopping_bag,
    "🌦" to R.drawable.sym_partly_cloudy_day,
    "📘" to R.drawable.sym_menu_book,
    "📝" to R.drawable.sym_edit_note,
)
