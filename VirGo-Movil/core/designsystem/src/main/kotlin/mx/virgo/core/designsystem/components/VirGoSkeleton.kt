package mx.virgo.core.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import mx.virgo.core.designsystem.motion.shimmer

const val SKELETON_TAG = "virgo_skeleton"

/** 042 RF-11: tarjeta esqueleto con brillo mientras carga la lista. */
@Composable
fun VirGoSkeletonCard(
    loadingDescription: String,
    modifier: Modifier = Modifier,
) {
    VirGoCard(modifier.fillMaxWidth().testTag(SKELETON_TAG).semantics { contentDescription = loadingDescription }) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SkeletonBlock(Modifier.fillMaxWidth().aspectRatio(PHOTO_RATIO), corner = 16.dp)
            SkeletonBlock(Modifier.fillMaxWidth(TITLE_WIDTH).height(18.dp))
            SkeletonBlock(Modifier.fillMaxWidth(LINE_WIDTH).height(14.dp))
        }
    }
}

@Composable
private fun SkeletonBlock(
    modifier: Modifier,
    corner: Dp = 8.dp,
) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier
            .clip(RoundedCornerShape(corner))
            .shimmer(base = scheme.surfaceVariant, highlight = scheme.surface),
    )
}

private const val PHOTO_RATIO = 16f / 9f
private const val TITLE_WIDTH = 0.6f
private const val LINE_WIDTH = 0.4f
