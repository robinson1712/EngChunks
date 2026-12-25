package com.example.studyheros.ui.profile

import com.example.studyheros.work.NotificationPermission
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.studyheros.work.LockScreenNotifier
import com.example.studyheros.data.local.SettingsStore
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.example.studyheros.domain.LockScreenVocab

/** Các dòng cài đặt từ vựng trên màn hình khoá: bật/tắt và chọn bao lâu đổi từ một lần. */
@Composable
fun LockVocabRows() {
    val context = LocalContext.current
    val store = remember { SettingsStore(context) }
    val scope = rememberCoroutineScope()
    val settings = store.data.collectAsState(initial = null).value ?: return
    val enabled = settings.lockVocabEnabled
    val minutes = LockScreenVocab.normalize(settings.lockVocabMinutes)
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) scope.launch { LockScreenNotifier.apply(context) }
    }

    SettingRow("🔒", Fun.Purple, "Từ vựng trên màn hình khoá", "Mỗi lần mở máy thấy một từ kèm nghĩa") {
        Switch(checked = enabled, onCheckedChange = {
            scope.launch { store.setLockVocabEnabled(it); LockScreenNotifier.apply(context) }
            if (it && NotificationPermission.shouldRequest(context)) permission.launch(NotificationPermission.NAME)
        })
    }
    Row(
        Modifier.horizontalScroll(rememberScrollState()).padding(start = 70.dp, end = 16.dp, bottom = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        LockScreenVocab.INTERVALS.forEach { m ->
            FilterChip(
                selected = m == minutes, enabled = enabled,
                onClick = { scope.launch { store.setLockVocabMinutes(m); LockScreenNotifier.apply(context) } },
                label = { Text(LockScreenVocab.label(m)) },
            )
        }
    }
}
