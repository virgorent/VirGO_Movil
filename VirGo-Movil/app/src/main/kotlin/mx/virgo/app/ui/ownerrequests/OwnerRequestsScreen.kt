package mx.virgo.app.ui.ownerrequests

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.RequestQuote
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import mx.virgo.app.R
import mx.virgo.app.refresh.RefreshableContent
import mx.virgo.app.ui.bookings.formatDate
import mx.virgo.app.ui.quotes.QuoteStatusBadge
import mx.virgo.core.designsystem.components.EmptyState
import mx.virgo.core.designsystem.components.ErrorBanner
import mx.virgo.core.designsystem.components.LoadingState
import mx.virgo.core.designsystem.components.VirGoCard
import mx.virgo.core.designsystem.components.VirGoPageBody
import mx.virgo.core.designsystem.components.VirGoRow
import mx.virgo.core.designsystem.components.VirGoRowDivider
import mx.virgo.core.designsystem.theme.VirGoTone
import mx.virgo.core.domain.Quote

/** «Solicitudes» del propietario: lista por estado y responder (024). */
@Composable
fun OwnerRequests(
    viewModel: OwnerRequestsViewModel = hiltViewModel(),
    /** Ayuda arriba del total; el proveedor arma ahí sus conceptos (`028` RF-02). */
    answerHelper: (@Composable (AnswerForm, (AnswerForm) -> Unit) -> Unit)? = null,
) {
    val state by viewModel.state.collectAsState()
    if (state.detail != null) BackHandler(onBack = viewModel::closeDetail)
    RefreshableContent(viewModel.refreshController, periodic = true, onRefresh = viewModel::refresh) {
        OwnerRequestsContent(
            state,
            OwnerRequestsActions(
                onTab = viewModel::selectTab,
                onOpen = { viewModel.open(it) },
                onRetry = { viewModel.refreshController.manualRefresh { viewModel.refresh() } },
                onRetryDetail = { id -> viewModel.refreshController.manualRefresh { viewModel.open(id) } },
                onForm = viewModel::updateForm,
                onSend = viewModel::send,
            ),
            answerHelper,
        )
    }
}

@Composable
internal fun OwnerRequestsContent(
    state: OwnerRequestsUiState,
    actions: OwnerRequestsActions,
    answerHelper: (@Composable (AnswerForm, (AnswerForm) -> Unit) -> Unit)? = null,
) {
    val detail = state.detail
    if (detail != null) {
        VirGoPageBody { RequestDetail(detail, actions, answerHelper) }
        return
    }
    VirGoPageBody {
        Tabs(state.tab, actions.onTab)
        if (state.failed) {
            ErrorBanner(
                message = stringResource(R.string.requests_error),
                actionLabel = stringResource(R.string.requests_retry),
                onAction = actions.onRetry,
            )
        }
        when {
            state.loading && state.quotes.isEmpty() ->
                LoadingState(message = stringResource(R.string.requests_loading))
            state.failed && state.quotes.isEmpty() -> Unit
            state.visible.isEmpty() ->
                VirGoCard {
                    EmptyState(
                        title = stringResource(emptyTitle(state.tab)),
                        text = stringResource(R.string.requests_empty_hint),
                        iconVector = Icons.Outlined.Inbox,
                    )
                }
            else -> RequestList(state.visible, actions.onOpen)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Tabs(
    selected: RequestsTab,
    onTab: (RequestsTab) -> Unit,
) {
    val label = stringResource(R.string.requests_tabs)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.semantics { contentDescription = label },
    ) {
        RequestsTab.entries.forEach { tab ->
            FilterChip(
                selected = tab == selected,
                onClick = { onTab(tab) },
                label = { Text(stringResource(tabLabel(tab))) },
            )
        }
    }
}

@Composable
private fun RequestList(
    quotes: List<Quote>,
    onOpen: (String) -> Unit,
) {
    VirGoCard {
        Column(Modifier.padding(horizontal = 16.dp)) {
            quotes.forEachIndexed { index, quote ->
                if (index > 0) VirGoRowDivider()
                VirGoRow(
                    title = quote.venueName,
                    subtitle =
                        stringResource(
                            R.string.requests_item,
                            quote.clientName,
                            quote.eventDate?.let(::formatDate).orEmpty(),
                            quote.guests,
                        ),
                    icon = Icons.Outlined.RequestQuote,
                    tone = VirGoTone.VIOLET,
                    standalone = false,
                    onClick = { onOpen(quote.id) },
                    trailing = { QuoteStatusBadge(quote.status) },
                    subtitleMaxLines = Int.MAX_VALUE,
                )
            }
        }
    }
}

@Composable
private fun RequestDetail(
    detail: RequestDetailState,
    actions: OwnerRequestsActions,
    answerHelper: (@Composable (AnswerForm, (AnswerForm) -> Unit) -> Unit)?,
) {
    val quote = detail.quote
    if (detail.failed && quote != null) {
        ErrorBanner(
            message = stringResource(R.string.requests_detail_error),
            actionLabel = stringResource(R.string.requests_retry),
            onAction = { actions.onRetryDetail(detail.quoteId) },
        )
    }
    when {
        quote != null -> AnswerSection(quote, detail, actions, answerHelper)
        detail.failed ->
            ErrorBanner(
                message = stringResource(R.string.requests_detail_error),
                actionLabel = stringResource(R.string.requests_retry),
                onAction = { actions.onRetryDetail(detail.quoteId) },
            )
        else -> LoadingState()
    }
}

private fun tabLabel(tab: RequestsTab): Int =
    when (tab) {
        RequestsTab.NEW -> R.string.requests_tab_new
        RequestsTab.ANSWERED -> R.string.requests_tab_answered
        RequestsTab.ALL -> R.string.requests_tab_all
    }

private fun emptyTitle(tab: RequestsTab): Int =
    when (tab) {
        RequestsTab.NEW -> R.string.requests_empty_new
        RequestsTab.ANSWERED -> R.string.requests_empty_answered
        RequestsTab.ALL -> R.string.requests_empty_all
    }
