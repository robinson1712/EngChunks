package com.example.studyheros.core

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Phạm vi coroutine sống cùng tiến trình app, cho việc nền ngắn (ghi database từ thông báo, worker...). */
val AppScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
