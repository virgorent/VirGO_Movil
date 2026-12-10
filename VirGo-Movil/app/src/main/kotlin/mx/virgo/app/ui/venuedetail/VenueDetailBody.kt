package mx.virgo.app.ui.venuedetail

import android.content.ActivityNotFoundException
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Directions
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import mx.virgo.app.R
import mx.virgo.app.ui.ownervenues.venueCategoryLabel
import mx.virgo.app.ui.place.distanceLabel
import mx.virgo.app.ui.providers.ReviewsSection
import mx.virgo.app.ui.safety.LocalSafetyActions
import mx.virgo.app.ui.safety.SafetySubject
import mx.virgo.core.designsystem.components.VirGoAnimatedIcon
import mx.virgo.core.designsystem.components.VirGoBadge
import mx.virgo.core.designsystem.components.VirGoCard
import mx.virgo.core.designsystem.components.VirGoIconKind
import mx.virgo.core.designsystem.components.VirGoOutlinedButton
import mx.virgo.core.designsystem.theme.VirGoIndigo
import mx.virgo.core.designsystem.theme.VirGoLilacSoft
import mx.virgo.core.designsystem.theme.VirGoTone
import mx.virgo.core.domain.PriceUnit
import mx.virgo.core.domain.ReportTarget
import mx.virgo.core.domain.VenueDetail
import mx.virgo.core.domain.directionsUrl
import mx.virgo.core.domain.geoPointOrNull
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

/** 042 RF-22: píldoras con íconos animados (capacidad, zona, tipo), descripción y lo que ofrece. */
@Composable
internal fun VenueDetailBody(
    venue: VenueDetail,
    distanceKm: Double? = null,
    /** `063`: con sesión se ofrece «Denunciar» al final; el visitante no lo ve. */
    reportable: Boolean = false,
    /** `065`: reseñas del salón; sin valor no se muestra la sección (otros usos del cuerpo). */
    reviews: DetailReviews? = null,
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        venue.capacity.takeIf { it > 0 }?.let {
            InfoPill(VirGoIconKind.PEOPLE, stringResource(R.string.venue_detail_capacity, it))
        }
        venue.zone?.takeIf { it.isNotBlank() }?.let { InfoPill(VirGoIconKind.PIN, it) }
        distanceKm?.let { km -> distanceLabel(km)?.let { InfoPill(VirGoIconKind.PIN, it) } }
        venue.categories.firstOrNull()?.let { InfoPill(VirGoIconKind.PARTY, venueCategoryLabel(it)) }
        if (venue.verified) {
            VirGoBadge(text = stringResource(R.string.venue_detail_verified), tone = VirGoTone.GREEN)
        }
    }
    venue.description?.let { description ->
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SectionTitle(R.string.venue_detail_about)
            Text(
                description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    OfferSection(venue)
    Directions(venue)
    // `065` RF-01 a RF-04: las reseñas del salón, con la misma sección que los proveedores.
    reviews?.let { ReviewsSection(it.reviews, failed = it.failed, replyLabel = R.string.reviews_owner_reply) }
    if (reportable) LocalSafetyActions.current?.invoke(SafetySubject(ReportTarget.VENUE, venue.id))
}

/** `051` RF-10: abre la ruta en Google Maps (app o navegador), sin pedir permisos a la app. */
@Composable
private fun Directions(venue: VenueDetail) {
    val url = directionsUrl(geoPointOrNull(venue.latitude, venue.longitude), venue.address) ?: return
    val context = LocalContext.current
    val noApp = stringResource(R.string.directions_no_app)
    VirGoOutlinedButton(
        onClick = {
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
            } catch (_: ActivityNotFoundException) {
                Toast.makeText(context, noApp, Toast.LENGTH_LONG).show()
            }
        },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Icon(Icons.Outlined.Directions, contentDescription = null, modifier = Modifier.size(18.dp))
        Text(stringResource(R.string.directions_open), modifier = Modifier.padding(start = 8.dp))
    }
}

@Composable
private fun InfoPill(
    kind: VirGoIconKind,
    text: String,
) {
    Row(
        Modifier
            .shadow(6.dp, PillShape, ambientColor = PillShadow, spotColor = PillShadow)
            .background(MaterialTheme.colorScheme.surface, PillShape)
            .padding(start = 8.dp, end = 12.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            Modifier.size(24.dp).background(VirGoLilacSoft, RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center,
        ) {
            VirGoAnimatedIcon(kind, tint = VirGoIndigo, size = 18.dp)
        }
        Text(text, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
    }
}

private val PillShape = RoundedCornerShape(12.dp)
private val PillShadow = Color(0x661E145A)

/** Calificación para el título sobre la foto. */
@Composable
internal fun detailRatingText(venue: VenueDetail): String = "★ " + ratingText(venue)

@Composable
private fun SectionTitle(text: Int) {
    Text(stringResource(text), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
}

/** Lo que ofrece el lugar: dirección, horas mínimas, tipo de espacio y amenidades, cada uno con su ícono. */
@Composable
private fun OfferSection(venue: VenueDetail) {
    val rows =
        buildList {
            venue.address?.let { add(Icons.Outlined.Place to it) }
            venue.minimumHours?.takeIf { it > 0 }?.let {
                add(Icons.Outlined.Schedule to stringResource(R.string.venue_detail_min_hours, it))
            }
            venue.categories.forEach { add(Icons.Outlined.Storefront to venueCategoryLabel(it)) }
            venue.amenities.forEach { add(Icons.Outlined.CheckCircle to it) }
        }
    if (rows.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionTitle(R.string.venue_detail_offers)
        VirGoCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                rows.forEach { (icon, text) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Icon(icon, contentDescription = null, tint = VirGoIndigo, modifier = Modifier.size(22.dp))
                        Text(text, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun ratingText(venue: VenueDetail): String =
    if (venue.ratingCount > 0) {
        stringResource(R.string.venue_detail_rating, "%.1f".format(venue.ratingAverage), venue.ratingCount)
    } else {
        stringResource(R.string.venue_detail_no_reviews)
    }

/** Sin sesión nunca se muestra precio, aunque llegara (006 ADR-02). */
@Composable
internal fun priceText(
    venue: VenueDetail,
    viewer: DetailViewer,
): String {
    val amount = venue.priceBase
    val unit = venue.priceUnit
    return when {
        viewer == DetailViewer.GUEST -> stringResource(R.string.venue_detail_price_login)
        amount == null || unit == null -> stringResource(R.string.venue_detail_price_quote)
        unit == PriceUnit.DAY -> stringResource(R.string.venue_detail_price_day, formatMxn(amount))
        else -> stringResource(R.string.venue_detail_price_hour, formatMxn(amount))
    }
}

/** Importe en MXN con la configuración regional del dispositivo (006 RF-12). */
internal fun formatMxn(
    amount: Double,
    locale: Locale = Locale.getDefault(),
): String =
    NumberFormat
        .getCurrencyInstance(locale)
        .apply {
            currency = Currency.getInstance("MXN")
            maximumFractionDigits = if (amount % 1.0 == 0.0) 0 else 2
            minimumFractionDigits = maximumFractionDigits
        }.format(amount)
