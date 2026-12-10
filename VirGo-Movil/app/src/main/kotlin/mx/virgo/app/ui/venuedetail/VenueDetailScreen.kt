package mx.virgo.app.ui.venuedetail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.SearchOff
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import mx.virgo.app.R
import mx.virgo.app.refresh.RefreshLifecycleEffect
import mx.virgo.app.ui.ownervenues.venueCategoryLabel
import mx.virgo.core.common.AppError
import mx.virgo.core.designsystem.components.ClaimFullBleed
import mx.virgo.core.designsystem.components.EmptyState
import mx.virgo.core.designsystem.components.ErrorBanner
import mx.virgo.core.designsystem.components.LoadingState
import mx.virgo.core.designsystem.components.VirGoButton
import mx.virgo.core.designsystem.components.VirGoCard
import mx.virgo.core.designsystem.components.VirGoOutlinedButton
import mx.virgo.core.designsystem.components.VirGoPageBody
import mx.virgo.core.designsystem.components.VirGoPageHeader
import mx.virgo.core.designsystem.components.VirGoPartyButton
import mx.virgo.core.designsystem.components.VirGoPhotoPager
import mx.virgo.core.designsystem.theme.VirGoInk
import mx.virgo.core.designsystem.theme.VirGoSun
import mx.virgo.core.designsystem.theme.pageBackground
import mx.virgo.core.domain.PriceUnit
import mx.virgo.core.domain.VenueDetail
import mx.virgo.core.domain.VenueReviews

@Composable
fun VenueDetailScreen(
    venueId: String,
    actions: VenueDetailActions,
    viewModel: VenueDetailViewModel = hiltViewModel(),
) {
    LaunchedEffect(venueId) { viewModel.load(venueId) }
    val state by viewModel.state.collectAsState()
    RefreshLifecycleEffect(viewModel.refreshController, onRefresh = viewModel::retry)
    VenueDetailContent(
        state,
        actions.copy(onRetry = { viewModel.refreshController.manualRefresh { viewModel.retry() } }),
    )
}

@Composable
internal fun VenueDetailContent(
    state: VenueDetailUiState,
    actions: VenueDetailActions,
) {
    val venue = state.venue
    if (venue != null) {
        VenueDetailLoaded(
            venue,
            state.viewer,
            actions,
            refreshFailed = state.error != null,
            distanceKm = state.distanceKm,
            reviews = DetailReviews(state.reviews, state.reviewsFailed),
        )
        return
    }
    Column(Modifier.fillMaxSize().background(pageBackground())) {
        VirGoPageHeader(
            title = stringResource(R.string.venue_detail_title),
            onBack = actions.onBack,
            backContentDescription = stringResource(R.string.venue_detail_back),
        )
        if (state.loading) {
            LoadingState(message = stringResource(R.string.venue_detail_loading))
        } else {
            DetailProblem(state.error, actions)
        }
    }
}

/**
 * 042 RF-23: foto alta de borde a borde con degradado de marca, nombre y calificación encima; la hoja
 * clara se monta sobre la foto con píldoras de datos y, abajo, la barra fija con precio y acciones.
 */
@Composable
private fun VenueDetailLoaded(
    venue: VenueDetail,
    viewer: DetailViewer,
    actions: VenueDetailActions,
    refreshFailed: Boolean = false,
    distanceKm: Double? = null,
    reviews: DetailReviews = DetailReviews(),
) {
    ClaimFullBleed(MaterialTheme.colorScheme.surface)
    Column(Modifier.fillMaxSize().background(pageBackground())) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Box {
                VirGoPhotoPager(
                    venue.photos,
                    pageLabel = { page, total -> stringResource(R.string.venue_photo_page, page, total) },
                    photoDescription = { page, total ->
                        stringResource(R.string.venue_photo_description, page, total, venue.name)
                    },
                    shape = RectangleShape,
                    ratio = DETAIL_PHOTO_RATIO,
                    showIndicator = false,
                )
                Box(Modifier.matchParentSize().background(DetailScrim))
                Row(
                    Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FloatingCircle {
                        IconButton(onClick = actions.onBack) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.venue_detail_back),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    // El corazón trae su propio círculo blanco (042 RF-12); envolverlo dejaría un círculo vacío.
                    actions.headerAction?.invoke(venue.id, venue.name)
                }
                DetailTitle(
                    venue,
                    Modifier.align(Alignment.BottomStart).padding(start = 18.dp, end = 18.dp, bottom = 34.dp),
                )
            }
            Column(
                Modifier
                    .offset(y = (-18).dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                    .background(pageBackground())
                    .padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                // 044: si falla una actualización se conserva el salón y se avisa arriba.
                if (refreshFailed) {
                    ErrorBanner(
                        message = stringResource(R.string.venue_detail_error),
                        actionLabel = stringResource(R.string.venue_detail_retry),
                        onAction = actions.onRetry,
                    )
                }
                VenueDetailBody(venue, distanceKm, reportable = viewer != DetailViewer.GUEST, reviews = reviews)
            }
        }
        DetailActions(venue, viewer, actions)
    }
}

@Composable
private fun FloatingCircle(content: @Composable () -> Unit) {
    Surface(shape = CircleShape, color = Color.White.copy(alpha = CIRCLE_ALPHA), contentColor = VirGoInk) {
        Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) { content() }
    }
}

/** `065`: reseñas del salón y si fallaron, juntas para no alargar la firma de `VenueDetailLoaded`. */
internal data class DetailReviews(
    val reviews: VenueReviews? = null,
    val failed: Boolean = false,
)

private const val CIRCLE_ALPHA = 0.92f
private const val DETAIL_PHOTO_RATIO = 0.95f
private val DetailScrim =
    Brush.verticalGradient(
        0f to Color(0x59140C50),
        0.3f to Color.Transparent,
        0.55f to Color(0x26281488),
        1f to Color(0xEB3B2FE0),
    )

@Composable
private fun DetailProblem(
    error: AppError?,
    actions: VenueDetailActions,
) {
    val missing = error == AppError.NotFound
    VirGoPageBody {
        VirGoCard {
            EmptyState(
                title = stringResource(if (missing) R.string.venue_detail_not_found else R.string.venue_detail_error),
                text =
                    stringResource(
                        if (missing) R.string.venue_detail_not_found_hint else R.string.venue_detail_error_hint,
                    ),
                iconVector = if (missing) Icons.Outlined.SearchOff else Icons.Outlined.CloudOff,
                action = {
                    if (missing) {
                        VirGoButton(onClick = actions.onBack, text = stringResource(R.string.venue_detail_back))
                    } else {
                        VirGoButton(onClick = actions.onRetry, text = stringResource(R.string.venue_detail_retry))
                    }
                },
            )
        }
    }
}

/** Barra fija con precio y acciones según quién mira (006 RF-07–RF-09). */
@Composable
internal fun DetailActions(
    venue: VenueDetail,
    viewer: DetailViewer,
    actions: VenueDetailActions,
) {
    Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 12.dp) {
        Column(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when (viewer) {
                DetailViewer.GUEST -> {
                    Hint(R.string.venue_detail_guest_hint)
                    ActionPair(onQuote = actions.onSignIn, onBook = actions.onSignIn)
                }
                DetailViewer.CLIENT -> {
                    val quote = actions.onQuote
                    val book = actions.onBook
                    if (quote == null || book == null) Hint(R.string.venue_detail_actions_soon)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        PriceBlock(venue, Modifier.weight(PRICE_WEIGHT))
                        Box(Modifier.weight(ACTIONS_WEIGHT)) {
                            ActionPair(
                                onQuote = { quote?.invoke(venue.id) },
                                onBook = { book?.invoke(venue.id) },
                                quoteEnabled = quote != null,
                                bookEnabled = book != null,
                            )
                        }
                    }
                }
                DetailViewer.OTHER_ROLE -> Hint(R.string.venue_detail_client_only)
            }
        }
    }
}

/** Precio grande y la unidad debajo («por hora · mín. 5 h»); sin precio, «Precio a cotizar». */
@Composable
private fun PriceBlock(
    venue: VenueDetail,
    modifier: Modifier = Modifier,
) {
    val amount = venue.priceBase
    val unit = venue.priceUnit
    Column(modifier) {
        if (amount == null || unit == null) {
            Text(
                stringResource(R.string.venue_detail_price_quote),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
            )
        } else {
            Text(formatMxn(amount), fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
            val per = stringResource(if (unit == PriceUnit.DAY) R.string.beta_per_day else R.string.beta_per_hour)
            val min = venue.minimumHours?.takeIf { it > 0 }?.let { stringResource(R.string.venue_detail_min_short, it) }
            Text(
                listOfNotNull(per, min).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private const val PRICE_WEIGHT = 0.9f
private const val ACTIONS_WEIGHT = 2f

/** 042 RF-21: «Cotizar» blanca con borde y «Reservar» con el degradado morado. */
@Composable
private fun ActionPair(
    onQuote: () -> Unit,
    onBook: () -> Unit,
    quoteEnabled: Boolean = true,
    bookEnabled: Boolean = true,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        VirGoOutlinedButton(onClick = onQuote, enabled = quoteEnabled, modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.venue_detail_quote), fontWeight = FontWeight.Bold)
        }
        VirGoPartyButton(
            onClick = onBook,
            enabled = bookEnabled,
            text = stringResource(R.string.venue_detail_book),
            modifier = Modifier.weight(BOOK_WEIGHT),
        )
    }
}

private const val BOOK_WEIGHT = 1.2f

@Composable
private fun Hint(text: Int) {
    Text(
        text = stringResource(text),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Sobre la foto: categoría y zona en amarillo, el nombre grande y la calificación. */
@Composable
private fun DetailTitle(
    venue: VenueDetail,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        val kicker =
            listOfNotNull(
                venue.categories.firstOrNull()?.let { venueCategoryLabel(it) },
                venue.zone?.takeIf { it.isNotBlank() },
            ).joinToString(" · ")
        if (kicker.isNotEmpty()) {
            Text(
                kicker.uppercase(),
                color = VirGoSun,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
            )
        }
        Text(
            venue.name,
            color = Color.White,
            fontSize = 25.sp,
            lineHeight = 28.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(top = 2.dp, bottom = 4.dp).semantics { heading() },
        )
        Text(detailRatingText(venue), color = Color.White.copy(alpha = 0.92f), fontSize = 13.sp)
    }
}
