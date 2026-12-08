package mx.virgo.app.ui.welcome

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import mx.virgo.app.R

/** 042 RF-24/RF-26: ícono Listón V en un cuadro translúcido y el nombre en blanco, sobre fondos de marca. */
@Composable
internal fun BrandMark(
    modifier: Modifier = Modifier,
    boxSize: Dp = 38.dp,
    fontSize: TextUnit = 18.sp,
) {
    Row(
        modifier = modifier.semantics(mergeDescendants = true) { heading() },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(boxSize)
                .clip(RoundedCornerShape(boxSize * BOX_RADIUS))
                .background(Color.White.copy(alpha = BOX_ALPHA)),
            contentAlignment = Alignment.Center,
        ) {
            // El vector del splash deja aire alrededor del trazo; se amplía para que la V llene el cuadro.
            Image(
                painterResource(R.drawable.ic_virgo_splash),
                contentDescription = null,
                modifier = Modifier.requiredSize(boxSize * MARK_SCALE),
            )
        }
        Text(
            stringResource(R.string.app_name),
            color = Color.White,
            fontWeight = FontWeight.ExtraBold,
            fontSize = fontSize,
        )
    }
}

private const val BOX_RADIUS = 0.32f
private const val BOX_ALPHA = 0.18f
private const val MARK_SCALE = 1.75f
