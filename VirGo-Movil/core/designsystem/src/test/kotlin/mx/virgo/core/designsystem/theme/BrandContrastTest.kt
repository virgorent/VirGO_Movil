package mx.virgo.core.designsystem.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 042 RNF-01: la paleta viva «Listón» cumple AA. Texto normal 4.5:1; íconos y elementos gráficos 3:1.
 * Los tonos vivos sin «Strong» (rosa, turquesa, lila) son decorativos y no llevan texto encima.
 */
class BrandContrastTest {
    @Test
    fun textOnBrandFillsMeetsAa() {
        assertRatio("white/indigo", Color.White, VirGoIndigo, AA_TEXT)
        assertRatio("white/pinkStrong", Color.White, VirGoPinkStrong, AA_TEXT)
        assertRatio("onSun/sun", VirGoOnSun, VirGoSun, AA_TEXT)
        assertRatio("indigo/white", VirGoIndigo, Color.White, AA_TEXT)
        assertRatio("tealText/white", VirGoTealText, Color.White, AA_TEXT)
        assertRatio("night/lilac", VirGoNight, VirGoLilac, AA_TEXT)
        assertRatio("night/nightPink", VirGoNight, VirGoNightPink, AA_TEXT)
    }

    @Test
    fun iconsOnBrandFillsMeetGraphicContrast() {
        assertRatio("white/tealStrong", Color.White, VirGoTealStrong, AA_GRAPHIC)
        assertRatio("white/pink", Color.White, VirGoPink, AA_GRAPHIC)
        assertRatio("white/lilac", Color.White, VirGoLilac, AA_GRAPHIC)
    }

    @Test
    fun colorSchemesUseTheAccessiblePairs() {
        assertRatio("light primary", LightColorScheme.onPrimary, LightColorScheme.primary, AA_TEXT)
        assertRatio("light tertiary", LightColorScheme.onTertiary, LightColorScheme.tertiary, AA_TEXT)
        assertRatio("dark primary", DarkColorScheme.onPrimary, DarkColorScheme.primary, AA_TEXT)
        assertRatio("dark tertiary", DarkColorScheme.onTertiary, DarkColorScheme.tertiary, AA_TEXT)
    }

    private fun assertRatio(
        pair: String,
        foreground: Color,
        background: Color,
        minimum: Float,
    ) {
        val high = maxOf(foreground.luminance(), background.luminance()) + LUMINANCE_OFFSET
        val low = minOf(foreground.luminance(), background.luminance()) + LUMINANCE_OFFSET
        val ratio = high / low
        assertTrue("$pair contrast $ratio < $minimum", ratio >= minimum)
    }
}

private const val AA_TEXT = 4.5f
private const val AA_GRAPHIC = 3f
private const val LUMINANCE_OFFSET = 0.05f
