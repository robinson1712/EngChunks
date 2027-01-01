package com.example.studyheros.ui.components

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import com.example.studyheros.R

/** Máy đang có mạng hay không, tự đổi theo mạng; [onOnline] chạy mỗi khi mạng trở lại. */
@Composable
fun rememberOnline(onOnline: () -> Unit = {}): Boolean {
    val cm = LocalContext.current.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    var online by remember { mutableStateOf(cm.activeNetwork != null) }
    DisposableEffect(cm) {
        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { online = true; onOnline() }
            override fun onLost(network: Network) { online = cm.activeNetwork != null }
        }
        cm.registerDefaultNetworkCallback(cb)
        onDispose { cm.unregisterNetworkCallback(cb) }
    }
    return online
}

/** Thanh báo ngoại tuyến; [onOnline] chạy mỗi khi mạng trở lại (chỗ gắn đồng bộ dữ liệu chờ gửi). */
@Composable
fun OfflineBar(onOnline: () -> Unit = {}) {
    val online = rememberOnline(onOnline)
    // MainActivity đọc cờ này để đổi màu giờ/pin và không cho màn bên dưới chừa thanh trạng thái lần nữa
    SideEffect { StatusBarTone.offline = !online }
    if (!online) Row(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.errorContainer).statusBarsPadding().padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically,
    ) {
        val color = MaterialTheme.colorScheme.onErrorContainer
        AppIcon(R.drawable.sym_wifi_off, size = 16.dp, tint = color)
        Text("Đang ngoại tuyến, vẫn học được các bài đã tải", textAlign = TextAlign.Center, color = color, style = MaterialTheme.typography.labelMedium)
    }
}
