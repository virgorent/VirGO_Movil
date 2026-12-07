package mx.virgo.app.ui.assistant

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Mail
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import mx.virgo.app.R
import mx.virgo.core.designsystem.components.ErrorBanner
import mx.virgo.core.domain.ChatMessage

@Composable
fun ClientAssistant(viewModel: AssistantViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsState()
    AssistantContent(
        state,
        AssistantActions(onInput = viewModel::changeInput, onSend = viewModel::send, onRetry = viewModel::retry),
    )
}

/**
 * `054`: conversación limpia, como los chats de IA modernos. La caja de texto queda fija abajo y la lista
 * baja sola al último mensaje (`053` RF-05 y RF-06).
 */
@Composable
internal fun AssistantContent(
    state: AssistantUiState,
    actions: AssistantActions,
) {
    val list = rememberLazyListState()
    val items = chatItems(state)
    LaunchedEffect(items.size) {
        if (items.isNotEmpty()) list.animateScrollToItem(items.lastIndex)
    }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        LazyColumn(
            state = list,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            items(items.size) { index -> ChatItemView(items[index], state.sending, actions) }
        }
        Composer(state, actions)
    }
}

/** Lo que muestra el chat, en orden: bienvenida (sin mensajes), mensajes, «escribiendo» y el error. */
private sealed interface ChatItem {
    data object Welcome : ChatItem

    data class Message(
        val message: ChatMessage,
    ) : ChatItem

    data object Thinking : ChatItem

    data class Problem(
        val problem: AssistantProblem,
    ) : ChatItem
}

private fun chatItems(state: AssistantUiState): List<ChatItem> =
    buildList {
        if (state.messages.isEmpty()) add(ChatItem.Welcome)
        state.messages.forEach { add(ChatItem.Message(it)) }
        if (state.sending) add(ChatItem.Thinking)
        state.problem?.let { add(ChatItem.Problem(it)) }
    }

@Composable
private fun ChatItemView(
    item: ChatItem,
    sending: Boolean,
    actions: AssistantActions,
) {
    when (item) {
        ChatItem.Welcome -> Welcome(sending, actions.onSend)
        is ChatItem.Message -> if (item.message.fromUser) UserBubble(item.message.text) else AiMessage(item.message)
        ChatItem.Thinking -> Thinking()
        is ChatItem.Problem -> {
            val retry = item.problem != AssistantProblem.UNAVAILABLE
            ErrorBanner(
                message = stringResource(item.problem.text()),
                actionLabel = if (retry) stringResource(R.string.booking_retry) else null,
                onAction = if (retry) actions.onRetry else null,
            )
        }
    }
}

/** `054` RF-01: ícono con brillo, título y las sugerencias como tarjetas de 2 columnas. */
@Composable
private fun Welcome(
    sending: Boolean,
    onSend: (String) -> Unit,
) {
    Column(
        Modifier.fillMaxWidth().padding(top = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier.size(64.dp).clip(RoundedCornerShape(22.dp)).background(SparkBrush),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Rounded.AutoAwesome,
                null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(34.dp),
            )
        }
        Text(
            stringResource(R.string.assistant_welcome_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            stringResource(R.string.assistant_welcome_text),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 300.dp),
        )
        Spacer(Modifier.size(6.dp))
        stringArrayResource(R.array.assistant_suggestions).toList().chunked(2).forEachIndexed { row, pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEachIndexed { column, question ->
                    SuggestionCard(
                        question = question,
                        icon = SUGGESTION_ICONS[(row * 2 + column) % SUGGESTION_ICONS.size],
                        enabled = !sending,
                        onClick = { onSend(question) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun SuggestionCard(
    question: String,
    icon: ImageVector,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier.heightIn(min = 96.dp),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
            Text(question, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        }
    }
}

/** `054` RF-02: burbuja índigo a la derecha. */
@Composable
private fun UserBubble(text: String) {
    val you = stringResource(R.string.assistant_you)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        Text(
            text,
            color = MaterialTheme.colorScheme.onPrimary,
            style = MaterialTheme.typography.bodyLarge,
            modifier =
                Modifier
                    .widthIn(max = 290.dp)
                    .clip(UserShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .clearAndSetSemantics { contentDescription = "$you $text" },
        )
    }
}

/** `054` RF-03 a RF-05: avatar, respuesta a todo lo ancho con formato, copiar y aviso de duda. */
@Composable
private fun AiMessage(message: ChatMessage) {
    val bot = stringResource(R.string.assistant_bot)
    val uncertain = if (message.uncertain) stringResource(R.string.assistant_uncertain) else null
    val plain = plainChat(message.text)
    val clipboard = LocalClipboardManager.current
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Spark()
        Column(Modifier.weight(1f)) {
            Column(
                Modifier.clearAndSetSemantics {
                    contentDescription = listOfNotNull("$bot $plain", uncertain).joinToString(". ")
                    liveRegion = LiveRegionMode.Polite
                },
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                parseChat(message.text).forEach { ChatBlockView(it) }
                uncertain?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            IconButton(onClick = { clipboard.setText(AnnotatedString(plain)) }) {
                Icon(
                    Icons.Outlined.ContentCopy,
                    stringResource(R.string.assistant_copy),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun ChatBlockView(block: ChatBlock) {
    when (block) {
        is ChatBlock.Paragraph -> Text(block.text, style = MaterialTheme.typography.bodyLarge)
        is ChatBlock.Item ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(block.marker, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                Text(block.text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            }
    }
}

private fun AssistantProblem.text(): Int =
    when (this) {
        AssistantProblem.UNAVAILABLE -> R.string.assistant_unavailable
        AssistantProblem.BUSY -> R.string.ai_busy
        AssistantProblem.FAILED -> R.string.assistant_failed
    }

private val UserShape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomEnd = 6.dp, bottomStart = 20.dp)
private val SUGGESTION_ICONS =
    listOf(Icons.Outlined.Payments, Icons.Outlined.Groups, Icons.Outlined.Mail, Icons.Outlined.Event)
