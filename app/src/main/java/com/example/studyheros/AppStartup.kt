package com.example.studyheros

import android.content.Context
import com.example.studyheros.ui.theme.Appearance
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import com.example.studyheros.data.local.AccountStorage
import com.example.studyheros.data.local.AiStore
import com.example.studyheros.data.local.LegacyPrefsImport
import com.example.studyheros.data.remote.Cloud
import com.example.studyheros.data.repository.AuthRepository
import com.example.studyheros.data.repository.ContentRepository
import com.example.studyheros.data.sync.UserSync
import com.example.studyheros.work.LockPageService
import com.example.studyheros.work.ReminderWorker

/**
 * Chuẩn bị dữ liệu mỗi lần tiến trình app khởi động (chỉ một lần dù màn hình bị tạo lại khi xoay):
 * xoá dữ liệu của khách, chép dữ liệu bản cũ vào database, nạp nội dung bài học.
 */
object AppStartup {
    private val _ready = MutableStateFlow(false)
    val ready: StateFlow<Boolean> = _ready.asStateFlow()
    private val mutex = Mutex()

    // Gọi khi: MainActivity vẽ lần đầu. Xong thì ready = true và MainActivity bỏ vòng xoay chờ.
    suspend fun run(context: Context) = mutex.withLock {
        if (_ready.value) return@withLock
        val app = context.applicationContext
        AuthRepository.ensureInit(app)
        Cloud.installAppCheckOnce(app)
        Appearance.load(app)
        ReminderWorker.schedule(app)
        LockPageService.sync(app)
        // phải xoá dữ liệu khách của lần mở trước trước khi có màn nào đọc database
        AccountStorage.wipeGuestData(app)
        AiStore.deleteOldKeys(app)
        LegacyPrefsImport.runOnce(app)
        ContentRepository.load(app)
        // đặt sau cùng để việc nạp và chuyển dữ liệu ở trên không kích hoạt đồng bộ
        UserSync.watch(app)
        _ready.value = true
    }
}
