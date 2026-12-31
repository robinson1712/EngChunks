package com.example.studyheros.data.local.seed

import com.example.studyheros.domain.model.Chunk

/** Một cụm mẫu; [v] là các biến thể không suy ra được từ chữ đầu (động từ bất quy tắc). */
internal fun c(id: String, t: String, text: String, meaning: String, ex: String, vi: String, vararg v: String) =
    Chunk(id, t, text, meaning, ex, v.toList(), vi)
