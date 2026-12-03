package mx.virgo.core.designsystem.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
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
    Column(modifier = Modifier.fillMaxSize()) {
        TextButton(
            onClick = onRefresh,
            enabled = !isRefreshing,
            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp),
        ) {
            Text(stringResource(if (isRefreshing) R.string.refresh_in_progress else R.string.refresh_action))
        }
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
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
}
