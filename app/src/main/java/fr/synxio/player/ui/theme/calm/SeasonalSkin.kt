package fr.synxio.player.ui.theme.calm

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import fr.synxio.player.data.repo.Occasion

/** Les deux couleurs de commande restent assez sombres pour les libellés blancs. */
internal data class SeasonalSkin(
    val night: Color,
    val day: Color,
    val first: Color,
    val second: Color,
    val light: Color,
    val radius: Int,
) {
    val action = Brush.horizontalGradient(listOf(first, second))
    val shapes = Shapes(
        extraSmall = RoundedCornerShape((radius / 3).dp),
        small = RoundedCornerShape((radius / 2).dp),
        medium = RoundedCornerShape(radius.dp),
        large = RoundedCornerShape((radius + 6).dp),
        extraLarge = RoundedCornerShape((radius + 10).dp),
    )

    fun apply(scheme: ColorScheme, seed: Color, dark: Boolean, black: Boolean): ColorScheme {
        val base = if (dark) night else day
        val background = if (black) Color.Black else base
        val surface = lerp(background, seed, if (dark) .085f else .045f)
        val raised = lerp(surface, scheme.onSurface, if (dark) .06f else .025f)
        val accent = AccentResolver.resolve(seed, raised)
        return scheme.copy(
            background = background, surface = background,
            surfaceContainerLowest = if (black) Color.Black else lerp(base, scheme.onSurface, .035f),
            surfaceContainerLow = background, surfaceContainer = surface,
            surfaceContainerHigh = raised, surfaceContainerHighest = lerp(raised, scheme.onSurface, .06f),
            secondaryContainer = lerp(surface, light, if (dark) .18f else .11f),
            onSecondaryContainer = scheme.onSurface,
            outlineVariant = lerp(surface, light, .24f),
            primary = accent, onPrimary = AccentResolver.onAccent(accent),
        )
    }
}

internal val Occasion.skin: SeasonalSkin
    get() = seasonalSkins.getValue(this)

private val seasonalSkins = mapOf(
    Occasion.SPRING to SeasonalSkin(Color(0xff09221f), Color(0xfff0fcf5), Color(0xff006249), Color(0xff345b34), Color(0xffffb6d2), 24),
    Occasion.SUMMER to SeasonalSkin(Color(0xff082132), Color(0xfffff8e7), Color(0xff995000), Color(0xff00617a), Color(0xff36dcf6), 22),
    Occasion.AUTUMN to SeasonalSkin(Color(0xff25160f), Color(0xfffff4e7), Color(0xff93400e), Color(0xff773522), Color(0xfff6b458), 14),
    Occasion.WINTER to SeasonalSkin(Color(0xff0a1c30), Color(0xffedf8ff), Color(0xff005789), Color(0xff3845a0), Color(0xffc2efff), 12),
    Occasion.CHRISTMAS to SeasonalSkin(Color(0xff091f1a), Color(0xfffff8ea), Color(0xffa51b36), Color(0xff8a3030), Color(0xff36c693), 16),
    Occasion.NEW_YEAR to SeasonalSkin(Color(0xff0e1030), Color(0xfff4f2ff), Color(0xff5030af), Color(0xff1a509d), Color(0xffffd477), 18),
    Occasion.HALLOWEEN to SeasonalSkin(Color(0xff210f29), Color(0xfffff4ed), Color(0xffa53c0a), Color(0xff6a228d), Color(0xffc98dff), 8),
    Occasion.VALENTINE to SeasonalSkin(Color(0xff290e1e), Color(0xfffff0f5), Color(0xffa51c51), Color(0xff962663), Color(0xffffbbd3), 26),
    Occasion.BIRTHDAY to SeasonalSkin(Color(0xff231133), Color(0xfffcf4ff), Color(0xff8122a4), Color(0xffac2059), Color(0xffffd367), 24),
    Occasion.CUSTOM to SeasonalSkin(Color(0xff0b1c28), Color(0xffedfafa), Color(0xff006174), Color(0xff34469d), Color(0xffc79cff), 18),
)

@Composable
internal fun seasonalRadius(default: Int) = (LocalSeason.current?.occasion?.skin?.radius ?: default).dp
