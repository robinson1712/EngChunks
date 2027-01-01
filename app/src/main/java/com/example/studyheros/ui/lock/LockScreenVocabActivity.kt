package com.example.studyheros.ui.lock

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.studyheros.ui.theme.StudyHerosTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Trang từ vựng nằm trên màn hình khoá. Vuốt ngang để đổi từ, vuốt lên thì trang trượt đi và điện thoại hỏi mật khẩu.
 * Không tự mở khoá máy: mã PIN/vân tay vẫn như cũ.
 */
// AI GỌI: LockPageService gọi show mỗi lần tắt màn hình. Không có nút nào mở trang này từ trong app
// ĐỌC/GHI: không tự đọc ghi; giao cho LockScreenVocabViewModel -> LockScreenNotifier
// THAO TÁC: vuốt và nút nằm trong LockScreenVocabScreen; vuốt lên thì chạy askPassword
class LockScreenVocabActivity : ComponentActivity() {
    private val vm: LockScreenVocabViewModel by viewModels()
    private var shown by mutableIntStateOf(0)

    private var wasLocked = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        opened = true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) setShowWhenLocked(true)
        else @Suppress("DEPRECATION") window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
        val bars = SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(bars, bars)
        closeWhenUnlocked()
        vm.load()
        setContent {
            // key: tắt rồi bật lại màn hình khi đang vuốt dở thì trang về vị trí đầu
            StudyHerosTheme(darkTheme = true) { key(shown) { LockScreenVocabScreen(vm, onSwipedUp = ::askPassword) } }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        opened = true
        shown++
        wasLocked = false
        vm.load()
    }

    /**
     * Mở khoá bằng vân tay/khuôn mặt/PIN khi trang đang hiện: nhường chỗ cho điện thoại. Tự xem trạng thái khoá vì
     * ACTION_USER_PRESENT không chắc đến khi có trang nằm trên màn hình khoá.
     */
    private fun closeWhenUnlocked() = lifecycleScope.launch {
        val keyguard = getSystemService(KeyguardManager::class.java)
        repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                val locked = keyguard.isKeyguardLocked
                if (wasLocked && !locked) close()
                wasLocked = locked
                delay(300)
            }
        }
    }

    /**
     * Mở thẳng màn nhập mật khẩu của máy. Trang đã trượt đi nên kết quả nào cũng đóng: nhập đúng thì vào máy, bỏ ngang thì còn
     * lại màn hình khoá, máy không khoá thì báo lỗi ngay. Phải chờ kết quả vì đóng sớm thì Android bỏ luôn yêu cầu.
     */
    private fun askPassword() {
        val at = shown
        // tắt màn hình lúc đang hỏi mật khẩu cũng là bỏ ngang, nhưng khi đó trang đã được đặt lại cho lần bật sau
        fun done() { if (at == shown) close() }
        getSystemService(KeyguardManager::class.java).requestDismissKeyguard(this, object : KeyguardManager.KeyguardDismissCallback() {
            override fun onDismissSucceeded() = done()
            override fun onDismissCancelled() = done()
            override fun onDismissError() = done()
        })
    }

    private fun close() {
        finish()
        @Suppress("DEPRECATION") overridePendingTransition(0, 0) // trang đã tự trượt ra ngoài
    }

    companion object {
        /** Trang đã thật sự lên sau lần [show] gần nhất. Có máy lặng lẽ chặn app nền mở màn hình, startActivity không báo lỗi. */
        @Volatile
        var opened = false
            private set

        fun show(context: Context) {
            opened = false
            context.startActivity(
                Intent(context, LockScreenVocabActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION),
            )
        }
    }
}
