package mx.virgo.core.designsystem.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import mx.virgo.core.designsystem.R

/** El contenido conserva su propio scroll, incluso en estados vacíos y de error. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VirGoRefreshContainer(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    content: @Composable () -> Unit,
) {
    val label = stringResource(R.string.refresh_action)
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier =
            Modifier
                .fillMaxSize()
                .semantics {
                    customActions =
                        if (isRefreshing) {
                            emptyList()
                        } else {
                            listOf(
                                CustomAccessibilityAction(label) {
                                    onRefresh()
                                    true
                                },
                            )
                        }
                },
    ) {
        content()
    }
}
