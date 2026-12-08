package mx.virgo.app.ui.welcome

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import mx.virgo.app.R
import mx.virgo.core.designsystem.components.ClaimFullBleed
import mx.virgo.core.designsystem.components.VirGoPillShape
import mx.virgo.core.designsystem.motion.pressScale
import mx.virgo.core.designsystem.theme.VirGoIndigo
import mx.virgo.core.designsystem.theme.VirGoSun

/** 042 RF-24: bienvenida del visitante nuevo con foto de fondo, degradado de marca y tres salidas. */
@Composable
fun WelcomeScreen(
    onRegister: () -> Unit,
    onLogin: () -> Unit,
    onBrowse: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ClaimFullBleed(WelcomeBottom)
    Box(modifier.fillMaxSize().background(WelcomeBottom)) {
        Image(
            painterResource(R.drawable.venue_cat_elegante),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().clearAndSetSemantics {},
        )
        Box(Modifier.fillMaxSize().background(WelcomeScrim))
        BoxWithConstraints(Modifier.fillMaxSize().statusBarsPadding()) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight)
                    .padding(start = 22.dp, end = 22.dp, top = 16.dp, bottom = 26.dp),
            ) {
                BrandMark()
                Spacer(Modifier.weight(1f).heightIn(min = 120.dp))
                WelcomeActions(onRegister, onLogin, onBrowse)
            }
        }
    }
}

@Composable
private fun WelcomeActions(
    onRegister: () -> Unit,
    onLogin: () -> Unit,
    onBrowse: () -> Unit,
) {
    Column {
        WelcomeCopy()
        Spacer(Modifier.padding(top = 24.dp))
        LightButton(onClick = onRegister, text = stringResource(R.string.welcome_create))
        TextButton(
            onClick = onLogin,
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp).heightIn(min = 48.dp),
        ) {
            Text(
                buildAnnotatedString {
                    append(stringResource(R.string.welcome_have_account))
                    append(" ")
                    withStyle(SpanStyle(textDecoration = TextDecoration.Underline)) {
                        append(stringResource(R.string.welcome_login))
                    }
                },
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
        }
        TextButton(onClick = onBrowse, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(
                stringResource(R.string.welcome_browse),
                color = Color.White.copy(alpha = BROWSE_ALPHA),
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun WelcomeCopy() {
    val accent = stringResource(R.string.welcome_title_accent)
    val title = stringResource(R.string.welcome_title, accent)
    Text(
        buildAnnotatedString {
            val start = title.indexOf(accent)
            append(title)
            if (start >= 0) addStyle(SpanStyle(color = VirGoSun), start, start + accent.length)
        },
        color = Color.White,
        fontSize = 31.sp,
        lineHeight = 34.sp,
        fontWeight = FontWeight.ExtraBold,
        modifier = Modifier.semantics { heading() },
    )
    Text(
        stringResource(R.string.welcome_body),
        color = Color.White.copy(alpha = BODY_ALPHA),
        style = MaterialTheme.typography.bodyLarge,
        modifier = Modifier.padding(top = 10.dp),
    )
}

/** Botón blanco con texto índigo: sobre la foto destaca más que el degradado. */
@Composable
private fun LightButton(
    onClick: () -> Unit,
    text: String,
) {
    val interaction = remember { MutableInteractionSource() }
    Button(
        onClick = onClick,
        shape = VirGoPillShape,
        interactionSource = interaction,
        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = VirGoIndigo),
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .pressScale(interaction)
                .shadow(12.dp, VirGoPillShape, ambientColor = Color.Black, spotColor = Color.Black),
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
    }
}

private val WelcomeBottom = Color(0xFF2A1F8A)
private val WelcomeScrim =
    Brush.verticalGradient(
        0f to Color(0x66120D3D),
        0.3f to Color(0x1A120D3D),
        0.58f to Color(0xC03B2FE0),
        1f to WelcomeBottom,
    )
private const val BODY_ALPHA = 0.92f
private const val BROWSE_ALPHA = 0.85f
