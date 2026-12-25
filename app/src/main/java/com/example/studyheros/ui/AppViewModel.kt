package com.example.studyheros.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.studyheros.data.repository.AuthRepository
import com.example.studyheros.data.repository.ContentRepository
import com.example.studyheros.data.repository.UserRepository
import com.example.studyheros.domain.Account
import com.example.studyheros.domain.model.Chunk
import com.example.studyheros.domain.model.Question

/**
 * Dữ liệu cho khung điều hướng ([AppRoot]): tài khoản, quyền admin và tra câu hỏi/cụm của bài đang mở.
 * Sống cùng Activity nên dùng chung cho mọi màn.
 */
class AppViewModel(app: Application) : AndroidViewModel(app) {
    val account: Account get() = AuthRepository.account

    val isAdmin: Boolean get() = UserRepository.isAdmin

    fun question(id: String): Question? = ContentRepository.question(id)

    fun hasQuestion(id: String): Boolean = question(id) != null

    /** Các cụm gợi ý của [question]; có [ids] thì chỉ lấy cụm đã chọn, giữ thứ tự trong câu hỏi. */
    fun chunks(question: Question, ids: List<String>? = null): List<Chunk> =
        ContentRepository.chunks(question).let { all -> if (ids == null) all else all.filter { it.id in ids } }
}
