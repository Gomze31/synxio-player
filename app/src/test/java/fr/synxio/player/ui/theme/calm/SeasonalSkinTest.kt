package fr.synxio.player.ui.theme.calm

import androidx.compose.ui.graphics.Color
import fr.synxio.player.data.repo.Occasion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SeasonalSkinTest {
    @Test fun palettesKeepTextReadableAndBlackModeIntact() {
        for (occasion in Occasion.entries) {
            val skin = occasion.skin
            for (stop in listOf(skin.first, skin.second)) {
                assertTrue(occasion.name, AccentResolver.contrast(Color.White, stop) >= 4.5)
            }
            for (mode in listOf(CalmThemeMode.LIGHT, CalmThemeMode.DARK, CalmThemeMode.BLACK)) {
                val dark = mode != CalmThemeMode.LIGHT
                val black = mode == CalmThemeMode.BLACK
                val standard = OndeScheme.of(OndeSeed, dark, black)
                for (custom in seasonalColors) {
                    val seed = Color(custom ?: occasion.seed)
                    val colors = skin.apply(standard, seed, dark, black).toCalm(dark)
                    val context = "$occasion $mode $custom"
                    if (black) assertEquals(Color.Black, colors.background)
                    assertTrue(context, AccentResolver.contrast(colors.ink, colors.background) >= 7.0)
                    assertTrue(context, AccentResolver.contrast(colors.inkMuted, colors.surfaceRaised) >= 4.5)
                    assertTrue(context, AccentResolver.contrast(colors.accent, colors.surfaceRaised) >= 3.0)
                    assertTrue(context, AccentResolver.contrast(colors.onAccent, colors.accent) >= 4.5)
                }
            }
        }
    }
}
