package com.example.studyheros.ui.common

import android.app.Application
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.HasDefaultViewModelProviderFactory
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.MutableCreationExtras
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import java.util.UUID

/** Giữ ViewModelStore của từng lần mở màn hình, sống trong ViewModel của Activity nên qua được xoay màn hình. */
class ScreenStores : ViewModel() {
    private val stores = mutableMapOf<String, ViewModelStore>()

    fun get(token: String) = stores.getOrPut(token) { ViewModelStore() }

    fun clear(token: String) = stores.remove(token)?.clear()

    override fun onCleared() = stores.values.forEach { it.clear() }
}

/**
 * Phạm vi ViewModel cho một lần mở màn hình (giống điểm đến của navigation-compose): mở màn là ViewModel mới,
 * xoay màn hình vẫn giữ ViewModel cũ, rời màn hình thì ViewModel bị huỷ.
 */
@Composable
fun ScreenScope(content: @Composable () -> Unit) {
    val token = rememberSaveable { UUID.randomUUID().toString() }
    val holder: ScreenStores = viewModel()
    val activity = LocalActivity.current
    val app = LocalContext.current.applicationContext as Application
    val owner = remember(token) {
        object : ViewModelStoreOwner, HasDefaultViewModelProviderFactory {
            override val viewModelStore = holder.get(token)
            override val defaultViewModelProviderFactory: ViewModelProvider.Factory = ViewModelProvider.AndroidViewModelFactory.getInstance(app)
            override val defaultViewModelCreationExtras: CreationExtras =
                MutableCreationExtras().apply { set(ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY, app) }
        }
    }
    DisposableEffect(token) { onDispose { if (activity?.isChangingConfigurations != true) holder.clear(token) } }
    CompositionLocalProvider(LocalViewModelStoreOwner provides owner) { content() }
}
