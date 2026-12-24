package com.example.studyheros.ui.profile

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.studyheros.data.LockScreenNotifier
import com.example.studyheros.data.SettingsStore
import com.example.studyheros.domain.LockScreenVocab

/** Bật/tắt từ vựng trên màn hình khoá và chọn bao lâu đổi từ một lần. */
@Composable
fun LockVocabCard() {
    val context = LocalContext.current
    val store = remember { SettingsStore(context) }
    var enabled by remember { mutableStateOf(store.lockVocabEnabled) }
    var minutes by remember { mutableIntStateOf(LockScreenVocab.normalize(store.lockVocabMinutes)) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) LockScreenNotifier.apply(context)
    }

    Card(shape = RoundedCornerShape(24.dp), elevation = CardDefaults.cardElevation(2.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Từ vựng trên màn hình khoá", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Mỗi lần mở màn hình là thấy một từ kèm nghĩa; bấm \"Từ khác\" để đổi",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = enabled, onCheckedChange = {
                    enabled = it; store.lockVocabEnabled = it; LockScreenNotifier.apply(context)
                    if (it && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                        permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                })
            }
            Text("Đổi từ mỗi", color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LockScreenVocab.INTERVALS.forEach { m ->
                    FilterChip(
                        selected = m == minutes, enabled = enabled,
                        onClick = { minutes = m; store.lockVocabMinutes = m; LockScreenNotifier.apply(context) },
                        label = { Text(LockScreenVocab.label(m)) },
                    )
                }
            }
        }
    }
}
