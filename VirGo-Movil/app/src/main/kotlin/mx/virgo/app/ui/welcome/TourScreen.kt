package mx.virgo.app.ui.welcome

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import mx.virgo.app.R
import mx.virgo.core.designsystem.components.VirGoAnimatedIcon
import mx.virgo.core.designsystem.components.VirGoButton
import mx.virgo.core.designsystem.components.VirGoIconKind
import mx.virgo.core.designsystem.theme.VirGoIndigo
import mx.virgo.core.designsystem.theme.VirGoLilacSoft
import mx.virgo.core.designsystem.theme.VirGoMutedInk
import mx.virgo.core.designsystem.theme.VirGoPageSoft
import mx.virgo.core.designsystem.theme.pageBackground

private data class TourStep(
    @param:StringRes val title: Int,
    @param:StringRes val body: Int,
    @param:StringRes val toastTitle: Int,
    @param:StringRes val toastBody: Int,
    val icon: VirGoIconKind,
    @param:DrawableRes val photoA: Int,
    @param:DrawableRes val photoB: Int,
)

private val TourSteps =
    listOf(
        TourStep(
            R.string.tour_1_title,
            R.string.tour_1_body,
            R.string.tour_1_toast,
            R.string.tour_1_toast_body,
            VirGoIconKind.EXPLORE,
            R.drawable.venue_cat_jardines,
            R.drawable.venue_cat_elegante,
        ),
        TourStep(
            R.string.tour_2_title,
            R.string.tour_2_body,
            R.string.tour_2_toast,
            R.string.tour_2_toast_body,
            VirGoIconKind.BELL,
            R.drawable.venue_cat_elegante,
            R.drawable.venue_cat_haciendas,
        ),
        TourStep(
            R.string.tour_3_title,
            R.string.tour_3_body,
            R.string.tour_3_toast,
            R.string.tour_3_toast_body,
            VirGoIconKind.CALENDAR,
            R.drawable.venue_cat_alberca,
            R.drawable.venue_cat_jardines,
        ),
    )

/** 042 RF-25: recorrido de tres pasos que se ve una sola vez; «Saltar» lo termina en cualquier paso. */
@Composable
fun TourScreen(
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pager = rememberPagerState { TourSteps.size }
    val scope = rememberCoroutineScope()
    val last = pager.currentPage == TourSteps.lastIndex
    Column(modifier.fillMaxSize().background(pageBackground())) {
        HorizontalPager(state = pager, modifier = Modifier.weight(1f).fillMaxWidth()) { page ->
            TourArt(TourSteps[page])
        }
        val step = TourSteps[pager.currentPage]
        Column(
            Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, top = 18.dp, bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PagerDots(pager.currentPage, TourSteps.size)
            Text(
                stringResource(step.title),
                fontSize = 23.sp,
                lineHeight = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                stringResource(step.body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                Modifier.fillMaxWidth().padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onDone, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.tour_skip), color = VirGoMutedInk, fontWeight = FontWeight.SemiBold)
                }
                VirGoButton(
                    onClick = {
                        if (last) onDone() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
                    },
                    text = stringResource(if (last) R.string.tour_start else R.string.tour_next),
                    modifier = Modifier.width(150.dp),
                )
            }
        }
    }
}

@Composable
private fun PagerDots(
    current: Int,
    total: Int,
) {
    val description = stringResource(R.string.tour_step, current + 1, total)
    Row(
        Modifier.clearAndSetSemantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        repeat(total) { index ->
            val width by animateDpAsState(if (index == current) 22.dp else 7.dp, label = "dot")
            Box(
                Modifier
                    .height(7.dp)
                    .width(width)
                    .clip(CircleShape)
                    .background(if (index == current) VirGoIndigo else DotIdle),
            )
        }
    }
}

/** Ilustración: dos tarjetas de foto flotando y un aviso; es decorativa, TalkBack la omite. */
@Composable
private fun TourArt(step: TourStep) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(listOf(VirGoLilacSoft, VirGoPageSoft)))
            .clearAndSetSemantics {},
    ) {
        Box(Modifier.align(Alignment.Center).fillMaxWidth().height(ART_HEIGHT)) {
            FloatCard(
                step.photoA,
                Modifier.align(Alignment.TopStart).offset(x = 18.dp, y = 0.dp).rotate(FLOAT_TILT_LEFT),
            )
            FloatCard(
                step.photoB,
                Modifier.align(Alignment.TopEnd).offset(x = (-16).dp, y = 80.dp).rotate(FLOAT_TILT_RIGHT),
            )
            Row(
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 34.dp)
                    .fillMaxWidth()
                    .shadow(14.dp, ToastShape, ambientColor = ArtShadow, spotColor = ArtShadow)
                    .background(Color.White, ToastShape)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(34.dp).background(VirGoLilacSoft, CircleShape), contentAlignment = Alignment.Center) {
                    VirGoAnimatedIcon(step.icon, tint = VirGoIndigo, size = 22.dp)
                }
                Column {
                    Text(
                        stringResource(step.toastTitle),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = ArtInk,
                    )
                    Text(stringResource(step.toastBody), fontSize = 12.sp, color = VirGoMutedInk)
                }
            }
        }
    }
}

@Composable
private fun FloatCard(
    @DrawableRes photo: Int,
    modifier: Modifier,
) {
    Column(
        modifier
            .width(160.dp)
            .shadow(16.dp, FloatShape, ambientColor = ArtShadow, spotColor = ArtShadow)
            .background(Color.White, FloatShape)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Image(
            painterResource(photo),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().aspectRatio(PHOTO_RATIO).clip(RoundedCornerShape(10.dp)),
        )
        Box(
            Modifier
                .padding(horizontal = 2.dp)
                .height(8.dp)
                .fillMaxWidth(LINE_LONG)
                .background(LineFill, CircleShape),
        )
        Box(
            Modifier
                .padding(horizontal = 2.dp)
                .height(6.dp)
                .fillMaxWidth(LINE_SHORT)
                .background(LineFillSoft, CircleShape),
        )
    }
}

private val ART_HEIGHT = 380.dp
private const val FLOAT_TILT_LEFT = -6f
private const val FLOAT_TILT_RIGHT = 5f
private const val PHOTO_RATIO = 4f / 3f
private const val LINE_LONG = 0.75f
private const val LINE_SHORT = 0.45f
private val FloatShape = RoundedCornerShape(16.dp)
private val ToastShape = RoundedCornerShape(14.dp)
private val ArtShadow = Color(0x801E145A)
private val ArtInk = Color(0xFF18162B)
private val DotIdle = Color(0xFFD9D5EC)
private val LineFill = Color(0xFFE4E1F2)
private val LineFillSoft = Color(0xFFEFEDF7)
