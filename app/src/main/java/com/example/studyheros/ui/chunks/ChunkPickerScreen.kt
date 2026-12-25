package com.example.studyheros.ui.chunks

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.studyheros.data.Chunk
import com.example.studyheros.data.ContentRepository
import com.example.studyheros.data.Question
import com.example.studyheros.domain.ChunkSelection
import com.example.studyheros.ui.common.rememberSpeaker
import com.example.studyheros.ui.components.GradientHeader

@Composable
fun ChunkPickerScreen(
    question: Question,
    onBack: () -> Unit,
    onContinue: (List<Chunk>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val chunks = remember(question.id) { ContentRepository.chunks(question) }
    var selected by rememberSaveable { mutableStateOf(emptyList<String>()) }
    val speak = rememberSpeaker()

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GradientHeader("Chọn cụm muốn học", question.text, onBack = onBack)
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(chunks, key = { it.id }) { c ->
                ChunkCard(c, c.id in selected, onToggle = {
                    selected = ChunkSelection.toggle(selected.toSet(), c.id).toList()
                }, onSpeak = { speak(c.example) })
            }
        }
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp)) {
            Text(
                if (selected.size < ChunkSelection.MIN) "Đã chọn ${selected.size}/${ChunkSelection.MAX} cụm · chọn ít nhất ${ChunkSelection.MIN} cụm"
                else "Đã chọn ${selected.size}/${ChunkSelection.MAX} cụm",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp),
            )
            Button(
                onClick = { onContinue(chunks.filter { it.id in selected }) },
                enabled = ChunkSelection.canStart(selected),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Bắt đầu luyện", Modifier.padding(vertical = 6.dp), fontWeight = FontWeight.SemiBold) }
        }
    }
}

@Composable
private fun ChunkCard(c: Chunk, selected: Boolean, onToggle: () -> Unit, onSpeak: () -> Unit) {
    val primary = MaterialTheme.colorScheme.primary
    Card(
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) primary else MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        ),
        elevation = CardDefaults.cardElevation(if (selected) 4.dp else 1.dp),
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).clickable(onClick = onToggle),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(28.dp).clip(CircleShape).background(if (selected) primary else MaterialTheme.colorScheme.surface)
                    .padding(1.dp),
                contentAlignment = Alignment.Center,
            ) { Text(if (selected) "✓" else "", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold) }
            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                Text(c.text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(c.meaning, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("“${c.example}”", style = MaterialTheme.typography.bodySmall, fontStyle = FontStyle.Italic, modifier = Modifier.padding(top = 6.dp))
            }
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer).clickable(onClick = onSpeak),
                contentAlignment = Alignment.Center,
            ) { Text("🔊") }
        }
    }
}
