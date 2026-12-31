package com.example.studyheros.ui.chunks

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.studyheros.domain.model.Chunk
import com.example.studyheros.domain.model.Question
import com.example.studyheros.domain.ChunkSelection
import com.example.studyheros.ui.common.rememberSpeaker
import com.example.studyheros.ui.components.AppCard
import com.example.studyheros.ui.components.BottomActions
import com.example.studyheros.ui.components.GradientHeader
import com.example.studyheros.ui.components.Pill
import com.example.studyheros.ui.components.PrimaryButton
import com.example.studyheros.ui.components.SpeakButton
import com.example.studyheros.ui.theme.Appearance
import com.example.studyheros.ui.theme.Teal500

@Composable
fun ChunkPickerScreen(
    question: Question,
    chunks: List<Chunk>,
    onBack: () -> Unit,
    onContinue: (List<Chunk>) -> Unit,
    modifier: Modifier = Modifier,
    vm: ChunkPickerViewModel = viewModel(),
) {
    var selected by rememberSaveable { mutableStateOf(emptyList<String>()) }
    val speak = rememberSpeaker()
    val learned by remember(chunks) { vm.learned(chunks) }.collectAsState(emptySet())

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GradientHeader("Chọn cụm muốn học", question.text, onBack = onBack)
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(chunks, key = { it.id }) { c ->
                ChunkCard(c, c.id in selected, c.id in learned, onToggle = {
                    selected = ChunkSelection.toggle(selected.toSet(), c.id).toList()
                }, onSpeak = { speak(c.example) })
            }
        }
        BottomActions {
            Text(
                if (selected.size < ChunkSelection.MIN) "Đã chọn ${selected.size}/${ChunkSelection.MAX} cụm · chọn ít nhất ${ChunkSelection.MIN} cụm"
                else "Đã chọn ${selected.size}/${ChunkSelection.MAX} cụm",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp),
            )
            PrimaryButton("Bắt đầu luyện", { onContinue(chunks.filter { it.id in selected }) }, enabled = ChunkSelection.canStart(selected))
        }
    }
}

@Composable
private fun ChunkCard(c: Chunk, selected: Boolean, learned: Boolean, onToggle: () -> Unit, onSpeak: () -> Unit) {
    val primary = MaterialTheme.colorScheme.primary
    AppCard(
        Modifier.clickable(onClick = onToggle),
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        container = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(26.dp).clip(CircleShape).background(if (selected) primary else MaterialTheme.colorScheme.surface)
                    .border(2.dp, if (selected) primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center,
            ) { Text(if (selected) "✓" else "", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold) }
            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                Text(c.text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(c.meaning, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("“${c.example}”", style = MaterialTheme.typography.bodySmall, fontStyle = FontStyle.Italic, modifier = Modifier.padding(top = 6.dp))
                // xanh gốc chìm trên nền thẻ đang chọn nên tô đậm hơn (sáng hơn ở chế độ tối)
                if (learned) Pill("✓ Đã học", lerp(Teal500, if (Appearance.isDark()) Color.White else Color.Black, 0.35f), Modifier.padding(top = 8.dp))
            }
            SpeakButton(onSpeak)
        }
    }
}
