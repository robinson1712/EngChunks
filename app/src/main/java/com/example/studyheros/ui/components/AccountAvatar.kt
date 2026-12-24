package com.example.studyheros.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.studyheros.domain.Account
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URL

/** Ảnh đại diện Google của [account]; chưa tải được (hoặc là khách) thì hiện chữ cái đầu. */
@Composable
fun AccountAvatar(account: Account, size: Dp, modifier: Modifier = Modifier) {
    val photo by produceState<ImageBitmap?>(null, account.photoUrl) {
        value = account.photoUrl?.let { url ->
            withContext(Dispatchers.IO) {
                runCatching {
                    URL(url).openConnection().apply { connectTimeout = 8000; readTimeout = 8000 }
                        .getInputStream().use { BitmapFactory.decodeStream(it) }?.asImageBitmap()
                }.getOrNull()
            }
        }
    }
    Box(modifier.size(size).clip(CircleShape).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
        val bitmap = photo
        if (bitmap != null) {
            Image(bitmap, contentDescription = "Ảnh đại diện", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Text(account.initial, color = MaterialTheme.colorScheme.onPrimary, style = if (size < 56.dp) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
    }
}
