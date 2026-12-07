@file:Suppress("TooManyFunctions")

package mx.virgo.app.ui.beta

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import mx.virgo.app.R
import mx.virgo.app.ui.place.AddressSearchUi
import mx.virgo.app.ui.place.distanceLabel
import mx.virgo.app.ui.venuedetail.formatMxn
import mx.virgo.app.ui.welcome.BrandMark
import mx.virgo.core.designsystem.components.EmptyState
import mx.virgo.core.designsystem.components.VirGoButton
import mx.virgo.core.designsystem.components.VirGoCard
import mx.virgo.core.designsystem.components.VirGoHeroBackground
import mx.virgo.core.designsystem.components.VirGoOutlinedButton
import mx.virgo.core.designsystem.components.VirGoPhoto
import mx.virgo.core.designsystem.components.VirGoPillShape
import mx.virgo.core.designsystem.components.VirGoSkeletonCard
import mx.virgo.core.designsystem.motion.staggeredEnter
import mx.virgo.core.designsystem.theme.VirGoIndigo
import mx.virgo.core.designsystem.theme.VirGoIndigoNight
import mx.virgo.core.designsystem.theme.VirGoSun
import mx.virgo.core.designsystem.theme.pageBackground
import mx.virgo.core.domain.Venue
import java.text.Normalizer

/** Nombre de la cuenta con sesión, para el saludo del catálogo; `null` o vacío para el visitante. */
val LocalAccountName = staticCompositionLocalOf<String?> { null }

@Composable
fun BetaCatalogScreen(
    modifier: Modifier = Modifier,
    onLogin: (() -> Unit)? = null,
    onRegister: (() -> Unit)? = null,
    onOpenVenue: ((String) -> Unit)? = null,
    viewModel: BetaCatalogViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    // 043 RF-01: el permiso se pide solo al tocar «Cerca de mí».
    val permission =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            viewModel.onLocationPermission(granted)
        }
    val nearby =
        remember(viewModel) {
            NearbyActions(
                onNearMe = {
                    val granted =
                        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
                            PackageManager.PERMISSION_GRANTED
                    if (granted) {
                        viewModel.onLocationPermission(true)
                    } else {
                        permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                    }
                },
                onRadius = viewModel::selectRadius,
                onClear = viewModel::clearNearby,
                onSortNearest = viewModel::toggleSortNearest,
                onStartPointQuery = viewModel::searchStartPoint,
                onPickStartPoint = viewModel::pickStartPoint,
                onClearStartPoint = viewModel::clearStartPoint,
            )
        }
    val startSearch by viewModel.startPointSearch.state.collectAsState()
    BetaCatalogContent(
        state,
        viewModel::refresh,
        modifier,
        onLogin,
        onRegister,
        onOpenVenue,
        nearby,
        greetingName = LocalAccountName.current,
        startSearch = startSearch,
    )
}

/**
 * 042 RF-26: encabezado con degradado y buscador; el visitante ve «Mejor calificado» y accesos por zona,
 * el cliente un saludo y filtros por zona. La búsqueda filtra localmente por nombre, zona y categorías.
 * `onRegister` se conserva por compatibilidad: la bienvenida ya ofrece crear cuenta.
 */
@Suppress("UnusedParameter")
@Composable
internal fun BetaCatalogContent(
    state: BetaCatalogState,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    onLogin: (() -> Unit)? = null,
    onRegister: (() -> Unit)? = null,
    onOpenVenue: ((String) -> Unit)? = null,
    nearby: NearbyActions? = null,
    greetingName: String? = null,
    startSearch: AddressSearchUi = AddressSearchUi(),
) {
    var query by rememberSaveable { mutableStateOf("") }
    val visitor = onLogin != null
    // 051 RF-07/RF-08: cada tarjeta con su distancia y, si se pidió, del más cercano al más lejano.
    val measured = remember(state) { state.venuesWithDistance }
    val results = remember(measured, query) { filterVenues(measured, query) }
    val zones = remember(state.venues) { zonesOf(state.venues) }
    LazyColumn(
        modifier.fillMaxSize().background(pageBackground()),
        contentPadding = PaddingValues(bottom = 32.dp),
    ) {
        item {
            CatalogHero(
                query = query,
                onQuery = { query = it },
                onLogin = onLogin,
                greetingName = greetingName?.takeIf { !visitor },
                chips = if (visitor || state.venues.isEmpty()) emptyList() else zones.map { it.name },
            )
        }
        // 043: «Cerca de mí» bajo el buscador, con el mismo margen que las tarjetas.
        if (nearby != null && !state.failed) {
            item {
                Box(Modifier.padding(horizontal = 16.dp)) { NearbySection(state, nearby, onOpenVenue, startSearch) }
            }
        }
        when {
            state.loading -> item { Box(Modifier.padding(18.dp)) { CatalogLoading() } }
            state.failed ->
                item {
                    CatalogState(
                        Icons.Outlined.CloudOff,
                        R.string.beta_catalog_error,
                        R.string.beta_catalog_retry_hint,
                    ) {
                        VirGoButton(onClick = onRefresh, text = stringResource(R.string.beta_retry))
                    }
                }
            state.venues.isEmpty() ->
                item {
                    CatalogState(
                        Icons.Outlined.Storefront,
                        R.string.beta_catalog_empty,
                        R.string.beta_catalog_empty_hint,
                    ) {
                        VirGoOutlinedButton(onClick = onRefresh) { Text(stringResource(R.string.beta_refresh)) }
                    }
                }
            else -> catalogList(measured, results, zones, query, visitor, onOpenVenue, onRefresh) { query = it }
        }
    }
}

@Suppress("LongParameterList")
private fun LazyListScope.catalogList(
    venues: List<Venue>,
    results: List<Venue>,
    zones: List<ZoneTile>,
    query: String,
    visitor: Boolean,
    onOpenVenue: ((String) -> Unit)?,
    onRefresh: () -> Unit,
    onQuery: (String) -> Unit,
) {
    if (query.isBlank() && visitor) {
        topRated(venues)?.let { top ->
            item { SectionTitle(R.string.catalog_top_rated) }
            item { FeatureCard(top, onOpenVenue) }
        }
        if (zones.size > 1) {
            item { SectionTitle(R.string.catalog_by_zone) }
            item { ZoneTiles(zones.take(ZONE_TILES), onQuery) }
        }
    }
    item { SectionTitle(if (query.isBlank()) R.string.catalog_all else R.string.catalog_results) }
    if (results.isEmpty()) {
        item {
            CatalogState(
                Icons.Outlined.SearchOff,
                R.string.catalog_results,
                null,
                stringResource(R.string.catalog_no_results, query),
            ) {
                VirGoOutlinedButton(onClick = { onQuery("") }) { Text(stringResource(R.string.catalog_search_clear)) }
            }
        }
    }
    itemsIndexed(results, key = { _, venue -> venue.id }) { index, venue ->
        BetaVenueCard(
            venue,
            onOpenVenue,
            showPrice = !visitor,
            Modifier.padding(start = 18.dp, end = 18.dp, bottom = 16.dp).staggeredEnter(index),
        )
    }
    item {
        TextButton(onClick = onRefresh, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.beta_refresh), fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun CatalogHero(
    query: String,
    onQuery: (String) -> Unit,
    onLogin: (() -> Unit)?,
    greetingName: String?,
    chips: List<String>,
) {
    VirGoHeroBackground(contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 20.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (greetingName.isNullOrBlank()) {
                BrandMark(boxSize = 32.dp, fontSize = 16.sp)
            } else {
                Text(
                    stringResource(R.string.catalog_hello, greetingName.substringBefore(' ')),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = HELLO_ALPHA),
                )
            }
            Box(Modifier.weight(1f))
            if (onLogin != null) {
                TextButton(
                    onClick = onLogin,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(
                        stringResource(R.string.catalog_enter),
                        color = VirGoIndigo,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        modifier =
                            Modifier
                                .background(
                                    Color.White,
                                    VirGoPillShape,
                                ).padding(horizontal = 14.dp, vertical = 7.dp),
                    )
                }
            }
        }
        AccentTitle(Modifier.padding(top = 10.dp, bottom = 14.dp))
        SearchField(query, onQuery)
        if (chips.isNotEmpty()) ZoneChips(chips, query, onQuery)
    }
}

@Composable
private fun AccentTitle(modifier: Modifier) {
    val accent = stringResource(R.string.catalog_title_accent)
    val title = stringResource(R.string.catalog_title, accent)
    Text(
        buildAnnotatedString {
            append(title)
            val start = title.indexOf(accent)
            if (start >= 0) addStyle(SpanStyle(color = VirGoSun), start, start + accent.length)
        },
        color = Color.White,
        fontSize = 24.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.ExtraBold,
        modifier = modifier.semantics { heading() },
    )
}

@Composable
private fun SearchField(
    query: String,
    onQuery: (String) -> Unit,
) {
    val label = stringResource(R.string.catalog_search)
    Row(
        Modifier
            .fillMaxWidth()
            .shadow(12.dp, SearchShape, ambientColor = VirGoIndigoNight, spotColor = VirGoIndigoNight)
            .background(Color.White, SearchShape)
            .padding(start = 14.dp, end = 4.dp)
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Search, contentDescription = null, tint = SearchHint, modifier = Modifier.size(20.dp))
        BasicTextField(
            value = query,
            onValueChange = onQuery,
            singleLine = true,
            textStyle =
                TextStyle(
                    color = SearchInk,
                    fontSize = 14.sp,
                    fontFamily = MaterialTheme.typography.bodyMedium.fontFamily,
                ),
            cursorBrush = SolidColor(VirGoIndigo),
            modifier =
                Modifier
                    .weight(1f)
                    .padding(start = 10.dp, end = 6.dp, top = 12.dp, bottom = 12.dp)
                    .semantics { contentDescription = label },
            decorationBox = { inner ->
                if (query.isEmpty()) Text(label, color = SearchHint, fontSize = 14.sp)
                inner()
            },
        )
        if (query.isNotEmpty()) {
            IconButton(onClick = { onQuery("") }) {
                Icon(
                    Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.catalog_search_clear),
                    tint = SearchHint,
                )
            }
        }
    }
}

@Composable
private fun ZoneChips(
    zones: List<String>,
    query: String,
    onQuery: (String) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(top = 14.dp).horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val all = stringResource(R.string.catalog_all_chip)
        (listOf(all) + zones).forEach { zone ->
            val selected = if (zone == all) query.isBlank() else query.equals(zone, ignoreCase = true)
            Text(
                zone,
                color = if (selected) Color.White else SearchInk,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier =
                    Modifier
                        .clip(ChipShape)
                        .background(if (selected) ChipInk else Color.White)
                        .clickable(role = Role.Tab) { onQuery(if (zone == all) "" else zone) }
                        .heightIn(min = 40.dp)
                        .padding(horizontal = 14.dp, vertical = 11.dp),
            )
        }
    }
}

@Composable
private fun SectionTitle(title: Int) {
    Text(
        stringResource(title),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 10.dp).semantics { heading() },
    )
}

/** «Mejor calificado»: el salón con la calificación promedio más alta (con al menos una reseña). */
@Composable
private fun FeatureCard(
    venue: Venue,
    onOpen: ((String) -> Unit)?,
) {
    val openLabel = stringResource(R.string.venue_detail_open)
    Box(
        Modifier
            .padding(horizontal = 18.dp)
            .fillMaxWidth()
            .aspectRatio(FEATURE_RATIO)
            .clip(FeatureShape)
            .then(openModifier(onOpen, venue.id, openLabel)),
    ) {
        VirGoPhoto(
            venue.photos.firstOrNull(),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            shape = RectangleShape,
        )
        Box(Modifier.fillMaxSize().background(PhotoScrim))
        Column(Modifier.align(Alignment.BottomStart).padding(14.dp)) {
            Text(venue.name, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2)
            Text(
                listOfNotNull(
                    venue.zone?.takeIf { it.isNotBlank() },
                    venue.capacity.takeIf { it > 0 }?.let { stringResource(R.string.beta_capacity, it) },
                    "★ %.1f".format(venue.ratingAverage),
                ).joinToString(" · "),
                color = Color.White.copy(alpha = HELLO_ALPHA),
                fontSize = 12.sp,
            )
        }
    }
}

@Composable
private fun ZoneTiles(
    zones: List<ZoneTile>,
    onQuery: (String) -> Unit,
) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        zones.forEach { zone ->
            val label = stringResource(R.string.catalog_zone_open, zone.name)
            Box(
                Modifier
                    .weight(1f)
                    .aspectRatio(1f)
                    .clip(TileShape)
                    .clickable(onClickLabel = label, role = Role.Button) { onQuery(zone.name) },
            ) {
                VirGoPhoto(
                    zone.photo,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    shape = RectangleShape,
                )
                Box(Modifier.fillMaxSize().background(PhotoScrim))
                Text(
                    zone.name,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.align(Alignment.BottomStart).padding(8.dp),
                )
            }
        }
    }
}

/** 042 RF-11: esqueletos con brillo en lugar del indicador circular. */
@Composable
private fun CatalogLoading() {
    val description = stringResource(R.string.beta_loading)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        repeat(SKELETON_CARDS) { VirGoSkeletonCard(loadingDescription = description) }
        Text(description, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun CatalogState(
    icon: ImageVector,
    title: Int,
    text: Int?,
    textValue: String? = null,
    action: @Composable () -> Unit,
) {
    VirGoCard(Modifier.padding(horizontal = 18.dp, vertical = 8.dp).fillMaxWidth()) {
        EmptyState(
            title = stringResource(title),
            text = textValue ?: text?.let { stringResource(it) }.orEmpty(),
            iconVector = icon,
            action = action,
        )
    }
}

/**
 * 042 RF-23: tarjeta blanca con la foto redondeada adentro; toda la tarjeta abre el detalle. Debajo,
 * nombre y calificación, zona y capacidad y, con sesión, el precio. Sin destino sigue «Próximamente».
 */
@Composable
private fun BetaVenueCard(
    venue: Venue,
    onOpen: ((String) -> Unit)?,
    showPrice: Boolean,
    modifier: Modifier = Modifier,
) {
    val openLabel = stringResource(R.string.venue_detail_open)
    VirGoCard(modifier.fillMaxWidth()) {
        Column(Modifier.then(openModifier(onOpen, venue.id, openLabel)).padding(8.dp)) {
            // 036 RF-01: portada decorativa; el nombre ya lo lee la tarjeta.
            VirGoPhoto(
                venue.photos.firstOrNull(),
                contentDescription = null,
                modifier = Modifier.fillMaxWidth().aspectRatio(CARD_PHOTO_RATIO),
                shape = CardPhotoShape,
            )
            Column(
                Modifier.padding(start = 8.dp, end = 8.dp, top = 10.dp, bottom = 6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        venue.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    if (venue.ratingCount > 0) RatingLabel(venue.ratingAverage)
                }
                val sub =
                    listOfNotNull(
                        venue.zone?.takeIf { it.isNotBlank() },
                        venue.capacity.takeIf { it > 0 }?.let { stringResource(R.string.beta_capacity, it) },
                        venue.distanceKm?.let { distanceLabel(it) },
                    ).joinToString(" · ")
                if (sub.isNotEmpty()) MutedLine(sub)
                if (showPrice) venuePrice(venue)?.let { PriceLine(it) }
                if (onOpen == null) MutedLine(stringResource(R.string.beta_soon))
            }
        }
    }
}

private fun openModifier(
    onOpen: ((String) -> Unit)?,
    id: String,
    label: String,
): Modifier =
    if (onOpen != null) {
        Modifier.clickable(onClickLabel = label, role = Role.Button) { onOpen(id) }
    } else {
        Modifier
    }

@Composable
private fun RatingLabel(average: Double) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Icon(Icons.Rounded.Star, contentDescription = null, tint = VirGoSun, modifier = Modifier.size(15.dp))
        Text("%.1f".format(average), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun MutedLine(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun PriceLine(price: Pair<String, Int>) {
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(price.first) }
            append(" ")
            append(stringResource(price.second))
        },
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.padding(top = 2.dp),
    )
}

private fun venuePrice(venue: Venue): Pair<String, Int>? {
    val amount = venue.priceBaseAmount ?: return null
    val unit = if (venue.priceUnit.equals("day", ignoreCase = true)) R.string.beta_per_day else R.string.beta_per_hour
    return formatMxn(amount) to unit
}

/** El de mejor calificación; entre los que tienen foto primero, para que la portada luzca. */
internal fun topRated(venues: List<Venue>): Venue? {
    val rated = venues.filter { it.ratingCount > 0 }
    return (rated.filter { it.photos.isNotEmpty() }.ifEmpty { rated }).maxByOrNull { it.ratingAverage }
}

internal data class ZoneTile(
    val name: String,
    val photo: String?,
)

/** Zonas con más salones primero; la foto es la del primer salón de la zona que tenga una. */
internal fun zonesOf(venues: List<Venue>): List<ZoneTile> =
    venues
        .filter { !it.zone.isNullOrBlank() }
        .groupBy { it.zone!!.trim() }
        .entries
        .sortedByDescending { it.value.size }
        .map { (zone, list) -> ZoneTile(zone, list.firstNotNullOfOrNull { it.photos.firstOrNull() }) }

/** Búsqueda local sin acentos ni mayúsculas por nombre, zona y categorías (042 §9). */
internal fun filterVenues(
    venues: List<Venue>,
    query: String,
): List<Venue> {
    val needle = fold(query)
    if (needle.isEmpty()) return venues
    return venues.filter { venue ->
        (listOfNotNull(venue.name, venue.shortName, venue.zone) + venue.categories).any { fold(it).contains(needle) }
    }
}

private fun fold(text: String): String =
    Normalizer
        .normalize(text.trim().lowercase(), Normalizer.Form.NFD)
        .replace(DIACRITICS, "")

private val DIACRITICS = Regex("\\p{Mn}+")
private val SearchShape = RoundedCornerShape(16.dp)
private val ChipShape = RoundedCornerShape(14.dp)
private val FeatureShape = RoundedCornerShape(22.dp)
private val TileShape = RoundedCornerShape(16.dp)
private val CardPhotoShape = RoundedCornerShape(16.dp)
private val SearchInk = Color(0xFF18162B)
private val SearchHint = Color(0xFF77738F)
private val ChipInk = Color(0xFF18162B)
private val PhotoScrim = Brush.verticalGradient(0.35f to Color.Transparent, 1f to Color(0xE02A1F8A))
private const val HELLO_ALPHA = 0.9f
private const val FEATURE_RATIO = 16f / 11f
private const val CARD_PHOTO_RATIO = 4f / 3f
private const val ZONE_TILES = 3
private const val SKELETON_CARDS = 2
