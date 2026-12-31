package com.example.studyheros.data.local.db

import androidx.room.TypeConverter
import com.example.studyheros.domain.model.LessonStatus
import org.json.JSONArray

/** Kiểu Room không lưu trực tiếp: danh sách chuỗi lưu thành JSON, trạng thái bài lưu theo tên. */
class Converters {
    @TypeConverter fun fromList(v: List<String>): String = JSONArray(v).toString()

    @TypeConverter fun toList(v: String): List<String> = JSONArray(v).let { a -> (0 until a.length()).map(a::getString) }

    @TypeConverter fun fromStatus(v: LessonStatus): String = v.name

    @TypeConverter fun toStatus(v: String): LessonStatus = LessonStatus.entries.firstOrNull { it.name == v } ?: LessonStatus.HIDDEN
}
