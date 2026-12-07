package mx.virgo.app.ui.bookings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import mx.virgo.app.R
import mx.virgo.app.ui.venuedetail.formatMxn
import mx.virgo.core.designsystem.components.VirGoBadge
import mx.virgo.core.designsystem.components.VirGoButton
import mx.virgo.core.designsystem.components.VirGoCard
import mx.virgo.core.designsystem.components.VirGoOutlinedButton
import mx.virgo.core.designsystem.components.VirGoRow
import mx.virgo.core.designsystem.components.VirGoRowDivider
import mx.virgo.core.designsystem.theme.VirGoTone
import mx.virgo.core.domain.Booking
import mx.virgo.core.domain.BookingStatus
import java.math.BigDecimal
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** C23: datos del servidor; repite que no se cobró y que la fecha no está apartada (009 RF-06/RF-07). */
@Composable
internal fun BookingReceiptBody(
    booking: Booking,
    onMyBookings: (() -> Unit)?,
    onCatalog: (() -> Unit)?,
) {
    Text(
        text = stringResource(R.string.booking_receipt_folio, booking.folio),
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.semantics { heading() },
    )
    BookingStatusBadge(booking.status)
    VirGoCard {
        Column(Modifier.padding(horizontal = 16.dp)) {
            ReceiptRow(R.string.booking_receipt_venue, booking.venueName)
            ReceiptRow(R.string.booking_receipt_date, booking.date?.let(::formatDate).orEmpty())
            ReceiptRow(R.string.booking_receipt_hours, stringResource(R.string.booking_hours_value, booking.hours))
            ReceiptRow(R.string.booking_receipt_total, amount(booking.total))
            ReceiptRow(R.string.booking_receipt_deposit, amount(booking.deposit), last = true)
        }
    }
    BookingProgress(booking)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        onMyBookings?.let { VirGoButton(onClick = it, text = stringResource(R.string.booking_receipt_my_bookings)) }
        onCatalog?.let {
            VirGoOutlinedButton(onClick = it, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.booking_receipt_catalog))
            }
        }
    }
}

@Composable
internal fun BookingStatusBadge(status: BookingStatus) {
    val (text, tone) =
        when (status) {
            BookingStatus.PENDING_PAYMENT -> R.string.booking_status_pending to VirGoTone.AMBER
            BookingStatus.CONFIRMED -> R.string.booking_status_confirmed to VirGoTone.GREEN
            BookingStatus.CANCELLED -> R.string.booking_status_cancelled to VirGoTone.RED
            BookingStatus.UNKNOWN -> R.string.booking_status_unknown to VirGoTone.GRAY
        }
    VirGoBadge(text = stringResource(text), tone = tone)
}

/**
 * `053` RF-09: el estado del pago como pasos, con el actual resaltado y qué sigue. Una reservación
 * cancelada o en un estado desconocido muestra solo su aviso.
 */
@Composable
private fun BookingProgress(booking: Booking) {
    when (booking.status) {
        BookingStatus.CANCELLED ->
            Notice(R.string.booking_cancelled_notice, Icons.Outlined.Info, VirGoTone.RED)
        BookingStatus.UNKNOWN ->
            Notice(R.string.booking_receipt_notice, Icons.Outlined.Info, VirGoTone.AMBER)
        else -> BookingSteps(booking)
    }
}

@Composable
private fun BookingSteps(booking: Booking) {
    val confirmed = booking.status == BookingStatus.CONFIRMED
    // Pendiente de pago: el paso actual es pagar el anticipo; confirmada: todo listo.
    val current = if (confirmed) STEP_COUNT else 1
    val steps =
        listOf(
            R.string.booking_step_sent to null,
            R.string.booking_step_pay to stringResource(R.string.booking_step_pay_detail, amount(booking.deposit)),
            R.string.booking_step_owner to stringResource(R.string.booking_step_owner_detail),
            R.string.booking_step_done to null,
        )
    Text(
        stringResource(R.string.booking_steps_title),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.semantics { heading() },
    )
    VirGoCard {
        Column(Modifier.padding(horizontal = 16.dp)) {
            steps.forEachIndexed { index, (title, detail) ->
                if (index > 0) VirGoRowDivider()
                val done = index < current
                val active = index == current
                val state =
                    stringResource(
                        when {
                            done -> R.string.booking_step_state_done
                            active -> R.string.booking_step_state_current
                            else -> R.string.booking_step_state_pending
                        },
                    )
                VirGoRow(
                    title = stringResource(title),
                    subtitle = if (active || index == 2 && current == 1) detail else null,
                    icon = if (done) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                    tone =
                        if (done) {
                            VirGoTone.GREEN
                        } else if (active) {
                            VirGoTone.AMBER
                        } else {
                            VirGoTone.GRAY
                        },
                    standalone = false,
                    subtitleMaxLines = Int.MAX_VALUE,
                    modifier = Modifier.semantics { stateDescription = state },
                )
            }
        }
    }
    if (confirmed) Notice(R.string.booking_confirmed_notice, Icons.Outlined.CheckCircle, VirGoTone.GREEN)
}

@Composable
private fun Notice(
    text: Int,
    icon: ImageVector,
    tone: VirGoTone,
) {
    VirGoCard {
        VirGoRow(
            title = stringResource(text),
            icon = icon,
            tone = tone,
            standalone = false,
            subtitleMaxLines = Int.MAX_VALUE,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
    }
}

private const val STEP_COUNT = 4

/** Etiqueta arriba y valor completo abajo: sin cortes a 320 dp/fuente 2.0. */
@Composable
private fun ReceiptRow(
    label: Int,
    value: String,
    last: Boolean = false,
) {
    Column(Modifier.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            stringResource(label),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(value, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
    }
    if (!last) VirGoRowDivider()
}

@Composable
private fun amount(value: BigDecimal?): String =
    value?.let { formatMxn(it.toDouble()) } ?: stringResource(R.string.booking_unknown_amount)

/** Fecha en formato local (009 RF-10), siempre en español: la app solo existe en ese idioma. */
internal fun formatDate(date: LocalDate): String =
    date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(Locale.forLanguageTag("es-MX")))
