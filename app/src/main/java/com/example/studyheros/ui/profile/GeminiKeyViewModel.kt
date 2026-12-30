package com.example.studyheros.ui.profile

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyheros.data.local.GeminiKeyStore
import com.example.studyheros.data.repository.PhraseRepository
import com.example.studyheros.domain.GeminiKeys
import com.example.studyheros.domain.GeminiReply
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class KeyStatus(val label: String) {
    CHECKING("Đang thử…"),
    OK("Chạy tốt"),
    BAD("Khoá sai, đã xoá hoặc bị khoá"),
    NO_FREE_TIER("Project của khoá không có gói miễn phí"),
    NO_QUOTA("Hết lượt miễn phí, thử lại sau"),
    OFFLINE("Cần có mạng để thử"),
    FAILED("Chưa thử được, thử lại sau"),
}

/** Quản lý khoá Gemini trong cài đặt: dán thêm, thử, xoá. */
class GeminiKeyViewModel(app: Application) : AndroidViewModel(app) {
    private val store = GeminiKeyStore(app)

    val keys: StateFlow<List<String>> = store.keys.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _status = MutableStateFlow<Map<String, KeyStatus>>(emptyMap())
    val status: StateFlow<Map<String, KeyStatus>> = _status.asStateFlow()

    /** Đoạn đang dán trong hộp thoại; null = hộp thoại đóng. Giữ ở đây để xoay máy không mất mà cũng không ghi khoá ra trạng thái hệ thống. */
    private val _draft = MutableStateFlow<String?>(null)
    val draft: StateFlow<String?> = _draft.asStateFlow()

    fun setDraft(v: String?) { _draft.value = v }

    /** Lưu các khoá vừa dán rồi thử luôn từng khoá. */
    fun save() {
        val new = GeminiKeys.parse(_draft.value.orEmpty()) ?: return
        _draft.value = null
        viewModelScope.launch {
            store.add(new)
            val saved = store.current()
            new.filter { it in saved }.forEach(::check)
        }
    }

    fun check(key: String) {
        if (_status.value[key] == KeyStatus.CHECKING) return
        set(key, KeyStatus.CHECKING)
        viewModelScope.launch {
            set(
                key,
                when (PhraseRepository.check(getApplication(), key)) {
                    null -> KeyStatus.OFFLINE
                    is GeminiReply.Ok -> KeyStatus.OK
                    GeminiReply.BadKey -> KeyStatus.BAD
                    GeminiReply.NoFreeTier -> KeyStatus.NO_FREE_TIER
                    GeminiReply.NoQuota -> KeyStatus.NO_QUOTA
                    GeminiReply.Failed -> KeyStatus.FAILED
                },
            )
        }
    }

    fun remove(key: String) {
        viewModelScope.launch { store.remove(key) }
        _status.update { it - key }
    }

    private fun set(key: String, s: KeyStatus) = _status.update { it + (key to s) }
}
