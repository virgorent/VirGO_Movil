package mx.virgo.app.refresh

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import mx.virgo.core.designsystem.components.VirGoRefreshContainer

@Composable
fun RefreshLifecycleEffect(
    controller: RefreshController,
    periodic: Boolean = false,
    onRefresh: () -> Unit,
) {
    val owner = LocalLifecycleOwner.current
    val refresh by rememberUpdatedState(onRefresh)
    LaunchedEffect(owner, controller, periodic) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                controller.observe(periodic) { refresh() }
            }
        }
    }
    DisposableEffect(owner, controller) {
        onDispose { controller.stop() }
    }
}

@Composable
fun RefreshableContent(
    controller: RefreshController,
    periodic: Boolean = false,
    onRefresh: () -> Unit,
    content: @Composable () -> Unit,
) {
    RefreshLifecycleEffect(controller, periodic, onRefresh)
    val refreshing by controller.isRefreshing.collectAsStateWithLifecycle()
    VirGoRefreshContainer(refreshing, { controller.manualRefresh(onRefresh) }, content)
}
