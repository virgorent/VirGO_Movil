package mx.virgo.app.ui.notices

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.RequestQuote
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import mx.virgo.app.R
import mx.virgo.core.designsystem.components.EmptyState
import mx.virgo.core.designsystem.components.ErrorBanner
import mx.virgo.core.designsystem.components.LoadingState
import mx.virgo.core.designsystem.components.VirGoCard
import mx.virgo.core.designsystem.components.VirGoPageBody
import mx.virgo.core.designsystem.components.VirGoRow
import mx.virgo.core.designsystem.components.VirGoRowDivider
import mx.virgo.core.designsystem.theme.VirGoTone
import mx.virgo.core.domain.Notice
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** `046`: avisos de todos los roles; `onOpenLink` recibe el `link` del backend (`/quotes/…`). */
@Composable
fun NoticesInbox(
    onOpenLink: (String) -> Unit,
    viewModel: NoticesViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    NoticesContent(
        state,
        onOpen = { notice ->
            viewModel.open(notice)
            notice.link?.let(onOpenLink)
        },
        onMarkAll = viewModel::markAllRead,
        onRetry = viewModel::refresh,
    )
}

@Composable
internal fun NoticesContent(
    state: NoticesUiState,
    onOpen: (Notice) -> Unit,
    onMarkAll: () -> Unit,
    onRetry: () -> Unit,
) {
    VirGoPageBody {
        when (state.status) {
            NoticesStatus.LOADING -> LoadingState()
            NoticesStatus.UNAVAILABLE ->
                EmptyState(
                    title = stringResource(R.string.notices_unavailable),
                    text = stringResource(R.string.notices_unavailable_text),
                    iconVector = Icons.Outlined.NotificationsNone,
                )
            NoticesStatus.FAILED ->
                ErrorBanner(
                    stringResource(R.string.tools_error),
                    actionLabel = stringResource(R.string.booking_retry),
                    onAction = onRetry,
                )
            NoticesStatus.READY ->
                if (state.notices.isEmpty()) {
                    EmptyState(
                        title = stringResource(R.string.notices_empty),
                        text = stringResource(R.string.notices_empty_text),
                        iconVector = Icons.Outlined.NotificationsNone,
                    )
                } else {
                    if (state.unread > 0) {
                        TextButton(onClick = onMarkAll) { Text(stringResource(R.string.notices_mark_all)) }
                    }
                    NoticeList(state.notices, onOpen)
                }
        }
    }
}

@Composable
private fun NoticeList(
    notices: List<Notice>,
    onOpen: (Notice) -> Unit,
) {
    VirGoCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 16.dp)) {
            notices.forEachIndexed { index, notice ->
                if (index > 0) VirGoRowDivider()
                val unreadLabel = stringResource(R.string.notices_unread)
                VirGoRow(
                    title = notice.title,
                    subtitle = listOfNotNull(notice.body, noticeDate(notice.createdAt)).joinToString("\n"),
                    icon = noticeIcon(notice.type),
                    tone = if (notice.isRead) VirGoTone.GRAY else VirGoTone.VIOLET,
                    standalone = false,
                    subtitleMaxLines = Int.MAX_VALUE,
                    onClick = { onOpen(notice) },
                    trailing =
                        if (notice.isRead) {
                            null
                        } else {
                            {
                                Box(
                                    Modifier
                                        .size(10.dp)
                                        .background(MaterialTheme.colorScheme.primary, CircleShape)
                                        .semantics { contentDescription = unreadLabel },
                                )
                            }
                        },
                )
            }
        }
    }
}

private fun noticeIcon(kind: String?): ImageVector =
    when (kind) {
        "booking", "cancellation" -> Icons.Outlined.CalendarMonth
        "payment" -> Icons.Outlined.Payments
        "quote" -> Icons.Outlined.RequestQuote
        "message" -> Icons.Outlined.ChatBubbleOutline
        "reminder" -> Icons.Outlined.Schedule
        else -> Icons.Outlined.NotificationsNone
    }

private val NoticeFormatter =
    DateTimeFormatter
        .ofLocalizedDateTime(
            FormatStyle.MEDIUM,
            FormatStyle.SHORT,
        ).withLocale(Locale.forLanguageTag("es-MX"))

/** Fecha local legible; si el servidor manda otro formato, no se muestra. */
internal fun noticeDate(createdAt: String?): String? =
    createdAt?.let {
        runCatching {
            OffsetDateTime
                .parse(it)
                .atZoneSameInstant(java.time.ZoneId.systemDefault())
                .format(NoticeFormatter)
        }.getOrNull()
    }
