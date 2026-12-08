package mx.virgo.app.ui.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import mx.virgo.app.R
import mx.virgo.core.designsystem.components.VirGoHeroBackground
import mx.virgo.core.designsystem.theme.VirGoSun
import mx.virgo.core.designsystem.theme.pageBackground

/**
 * 042 RF-23/RF-27: arriba el degradado de marca con regreso, logo, título y frase; debajo, la hoja clara
 * que se monta 22 dp sobre el degradado (`AuthSheet`). `steps` dibuja el avance del registro.
 */
@Composable
internal fun AuthHero(
    title: String,
    body: String,
    onBack: () -> Unit,
    showLogo: Boolean = true,
    steps: Pair<Int, Int>? = null,
) {
    VirGoHeroBackground(contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 44.dp)) {
        IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
            Box(
                Modifier.size(36.dp).background(Color.White.copy(alpha = GLASS_ALPHA), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        if (showLogo) {
            Box(
                Modifier
                    .padding(top = 6.dp)
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = GLASS_ALPHA)),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painterResource(R.drawable.ic_virgo_splash),
                    contentDescription = null,
                    modifier = Modifier.requiredSize(92.dp),
                )
            }
        }
        Text(
            title,
            color = Color.White,
            fontSize = 24.sp,
            lineHeight = 28.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(top = 14.dp).semantics { heading() },
        )
        Text(
            body,
            color = Color.White.copy(alpha = BODY_ALPHA),
            fontSize = 13.sp,
            lineHeight = 19.sp,
            modifier = Modifier.padding(top = 4.dp),
        )
        steps?.let { (current, total) -> StepBars(current, total) }
    }
}

@Composable
private fun StepBars(
    current: Int,
    total: Int,
) {
    Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(total) { index ->
            Box(
                Modifier
                    .height(5.dp)
                    .width(if (index < current) 28.dp else 18.dp)
                    .clip(CircleShape)
                    .background(if (index < current) VirGoSun else Color.White.copy(alpha = GLASS_ALPHA)),
            )
        }
    }
}

/** Hoja clara con esquinas superiores redondeadas que se monta sobre el `AuthHero`. */
@Composable
internal fun AuthSheet(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .offset(y = (-22).dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .background(pageBackground())
            .padding(start = 18.dp, end = 18.dp, top = 22.dp, bottom = 8.dp),
        content = content,
    )
}

private const val GLASS_ALPHA = 0.18f
private const val BODY_ALPHA = 0.88f
