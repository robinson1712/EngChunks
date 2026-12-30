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
 * Trang từ vựng nằm trên màn hình khoá. Vuốt sang phải thì trang trượt đi, lộ hình nền rồi màn hình khoá của điện thoại.
 * Không mở khoá máy: mã PIN/vân tay vẫn như cũ.
 */
class LockPageActivity : ComponentActivity() {
    private val vm: LockPageViewModel by viewModels()
    private var shown by mutableIntStateOf(0)

    private var wasLocked = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        isOpen = true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) setShowWhenLocked(true)
        else @Suppress("DEPRECATION") window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
        val bars = SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(bars, bars)
        closeWhenUnlocked()
        vm.load()
        setContent {
            // key: tắt rồi bật lại màn hình khi đang vuốt dở thì trang về vị trí đầu
            StudyHerosTheme(darkTheme = true) { key(shown) { LockPageScreen(vm, onClosed = ::close) } }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        isOpen = true
        shown++
        wasLocked = false
        vm.load()
    }

    override fun onDestroy() {
        isOpen = false
        super.onDestroy()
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

    private fun close() {
        finish()
        @Suppress("DEPRECATION") overridePendingTransition(0, 0) // trang đã tự trượt ra ngoài
    }

    companion object {
        /** Trang đang tồn tại (kể cả khi màn hình tắt); launchMode singleInstance nên chỉ có một. */
        @Volatile var isOpen = false
            private set

        fun show(context: Context) {
            context.startActivity(
                Intent(context, LockPageActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION),
            )
        }
    }
}
