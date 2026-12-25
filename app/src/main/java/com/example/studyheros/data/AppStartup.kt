package com.example.studyheros.data

import android.content.Context
import com.example.studyheros.ui.theme.Appearance
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Phạm vi coroutine sống cùng tiến trình app, cho việc nền ngắn (ghi database từ thông báo, worker...). */
val AppScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

/**
 * Chuẩn bị dữ liệu mỗi lần tiến trình app khởi động (chỉ một lần dù màn hình bị tạo lại khi xoay):
 * xoá dữ liệu của khách, chép dữ liệu bản cũ vào database, nạp nội dung bài học.
 */
object AppStartup {
    private val _ready = MutableStateFlow(false)
    val ready: StateFlow<Boolean> = _ready.asStateFlow()
    private val mutex = Mutex()

    suspend fun run(context: Context) = mutex.withLock {
        if (_ready.value) return@withLock
        val app = context.applicationContext
        AuthRepository.ensureInit(app)
        AiCoach.installAppCheckOnce(app)
        Appearance.load(app)
        ReminderWorker.schedule(app)
        AccountStorage.wipeGuestData(app)
        LegacyPrefsImport.runOnce(app)
        ContentRepository.load(app)
        UserSync.watch(app)
        _ready.value = true
    }
}
