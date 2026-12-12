package fr.synxio.player.widget

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.media3.common.Player
import fr.synxio.player.R
import fr.synxio.player.ui.theme.calm.AccentResolver
import fr.synxio.player.ui.theme.calm.CalmPalettes
import fr.synxio.player.ui.theme.calm.Space
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Mappage pur état -> couleurs / libellés / cotes des widgets (Glance n'a pas de rendu JVM). */
class WidgetStyleTest {

    private val schemes = listOf(
        "clair" to WidgetColors.day(0),
        "sombre" to WidgetColors.night(0, black = false),
        "noir" to WidgetColors.night(0, black = true),
    )

    @Test
    fun `les fonds et encres reprennent les jetons Calme`() {
        assertEquals(CalmPalettes.Light.background, WidgetColors.day(0).background)
        assertEquals(CalmPalettes.Light.ink, WidgetColors.day(0).ink)
        assertEquals(CalmPalettes.Dark.background, WidgetColors.night(0, black = false).background)
        assertEquals(CalmPalettes.Dark.inkMuted, WidgetColors.night(0, black = false).inkMuted)
    }

    @Test
    fun `la variante noire est un noir pur`() {
        assertEquals(Color.Black, WidgetColors.night(0, black = true).background)
        assertNotEquals(Color.Black, WidgetColors.night(0, black = false).background)
    }

    @Test
    fun `sans accent de pochette le vermillon Synxio est utilise`() {
        assertEquals(CalmPalettes.Light.accent, WidgetColors.day(0).accent)
        assertEquals(CalmPalettes.Dark.accent, WidgetColors.night(0, black = false).accent)
    }

    @Test
    fun `l accent de pochette est conserve`() {
        val teal = Color(0xFF0F766E)
        assertEquals(teal, WidgetColors.day(teal.toArgb()).accent)
        assertEquals(teal, WidgetColors.night(teal.toArgb(), black = true).accent)
    }

    @Test
    fun `texte et icones respectent le contraste AA sur chaque fond`() {
        for ((name, s) in schemes) {
            assertTrue("encre $name", AccentResolver.contrast(s.ink, s.background) >= 4.5)
            assertTrue("encre atténuée $name", AccentResolver.contrast(s.inkMuted, s.background) >= 4.5)
            assertTrue("accent $name", AccentResolver.contrast(s.accent, s.background) >= 3.0)
            assertTrue("sur l'accent $name", AccentResolver.contrast(s.onAccent, s.accent) >= 4.5)
        }
    }

    @Test
    fun `la piste et la pochette vide se distinguent du fond`() {
        for ((name, s) in schemes) {
            assertNotEquals("piste $name", s.background, s.track)
            assertNotEquals("pochette vide $name", s.background, s.placeholder)
        }
    }

    @Test
    fun `la piste de progression se voit sur chaque fond`() {
        for ((name, s) in schemes) assertTrue("piste $name", AccentResolver.contrast(s.track, s.background) >= 1.5)
    }

    @Test
    fun `accents fixes et graines de pochette restent lisibles une fois resolus`() {
        val seeds = CalmPalettes.FixedAccents.flatMap { listOf(it.first, it.second) } +
            listOf(Color(0xFFFFD54F), Color(0xFF101010), Color(0xFFEEEEEE), Color(0xFF3355FF), Color(0xFFFF2288))
        val modes = listOf(
            CalmPalettes.Light.background to { c: Int -> WidgetColors.day(c) },
            CalmPalettes.Dark.background to { c: Int -> WidgetColors.night(c, black = false) },
            CalmPalettes.Black.background to { c: Int -> WidgetColors.night(c, black = true) },
        )
        for (seed in seeds) for ((bg, scheme) in modes) {
            val resolved = AccentResolver.resolve(seed, bg)
            val s = scheme(resolved.toArgb())
            assertTrue("accent $seed", AccentResolver.contrast(s.accent, s.background) >= 3.0)
            assertTrue("sur l'accent $seed", AccentResolver.contrast(s.onAccent, s.accent) >= 4.5)
        }
    }

    @Test
    fun `la pastille d une commande active est translucide`() {
        for ((_, s) in schemes) assertTrue(s.activeFill.alpha in 0.05f..0.3f)
    }

    @Test
    fun `l icone sur le bouton lecture se lit meme sur un accent clair`() {
        val yellow = Color(0xFFFFD54F)
        val s = WidgetColors.night(yellow.toArgb(), black = false)
        assertTrue(AccentResolver.contrast(s.onAccent, yellow) >= 4.5)
    }

    @Test
    fun `le libelle du bouton lecture dit l action a venir`() {
        assertEquals(R.string.widgets_action_pause, WidgetLabels.playPause(isPlaying = true))
        assertEquals(R.string.widgets_action_play, WidgetLabels.playPause(isPlaying = false))
    }

    @Test
    fun `le surtitre suit l etat de lecture`() {
        assertEquals(R.string.widget_eyebrow_live, WidgetLabels.eyebrow(WidgetSnapshot(mediaId = "1", live = true, isPlaying = true)))
        assertEquals(R.string.widget_eyebrow_playing, WidgetLabels.eyebrow(WidgetSnapshot(mediaId = "1", isPlaying = true)))
        assertEquals(R.string.widget_eyebrow_paused, WidgetLabels.eyebrow(WidgetSnapshot(mediaId = "1")))
    }

    @Test
    fun `les libelles des commandes disent leur etat`() {
        assertEquals(R.string.widgets_action_favorite_remove, WidgetLabels.favorite(true))
        assertEquals(R.string.widgets_action_favorite_add, WidgetLabels.favorite(false))
        assertEquals(R.string.widgets_shuffle_on, WidgetLabels.shuffle(true))
        assertEquals(R.string.widgets_shuffle_off, WidgetLabels.shuffle(false))
        assertEquals(R.string.widgets_repeat_one, WidgetLabels.repeat(Player.REPEAT_MODE_ONE))
        assertEquals(R.string.widgets_repeat_all, WidgetLabels.repeat(Player.REPEAT_MODE_ALL))
        assertEquals(R.string.widgets_repeat_off, WidgetLabels.repeat(Player.REPEAT_MODE_OFF))
    }

    @Test
    fun `l icone de repetition distingue le mode un titre`() {
        assertEquals(R.drawable.ic_widget_repeat_one, WidgetLabels.repeatIcon(Player.REPEAT_MODE_ONE))
        assertEquals(R.drawable.ic_widget_repeat, WidgetLabels.repeatIcon(Player.REPEAT_MODE_ALL))
    }

    @Test
    fun `les cibles tactiles font au moins 48 dp et suivent la grille`() {
        assertTrue(WidgetMetrics.touchTarget >= Space.touchTarget)
        assertTrue(WidgetMetrics.playButton >= Space.touchTarget)
        assertEquals(Space.l, WidgetMetrics.padding)
    }

    @Test
    fun `les rendus d une ancienne version sont refaits`() {
        assertTrue(WidgetArtRenderer.isCurrent("/data/widget/art_1f${WidgetArtRenderer.VERSION}.png"))
        assertTrue(!WidgetArtRenderer.isCurrent("/data/widget/art_1fl1.png"))
        assertTrue(!WidgetArtRenderer.isCurrent(""))
    }

    @Test
    fun `seul le bouton lecture porte un degrade, sans halo ni lueur`() {
        val files = File("src/main/java/fr/synxio/player/widget").listFiles().orEmpty().toList() +
            File("src/main/res/drawable").listFiles().orEmpty().filter { it.name.contains("widget") } +
            File("src/main/res/layout").listFiles().orEmpty().filter { it.name.contains("widget") }
        assertTrue("Fichiers de widgets introuvables depuis ${File(".").absolutePath}", files.size > 10)
        // Lumen 2 : un seul dégradé (le bouton lecture et son aperçu), jamais d'aurore ni de lueur
        // (Glance ne les dessine pas, et un widget doit rester lisible sur tout fond d'écran).
        val gradientFiles = setOf("widget_play_signature.xml", "widget_preview_play.xml")
        val effects = Regex("""halo|glow|backdrop|aurora|RadialGradient""", RegexOption.IGNORE_CASE)
        val gradient = Regex("""<gradient|LinearGradient""")
        val offences = files.filter { it.isFile }.flatMap { f ->
            f.readLines().mapIndexedNotNull { i, l ->
                val bad = effects.containsMatchIn(l) || (f.name !in gradientFiles && gradient.containsMatchIn(l))
                if (bad) "${f.name}:${i + 1} : ${l.trim()}" else null
            }
        }
        assertTrue("Effets hors du bouton lecture :\n" + offences.joinToString("\n"), offences.isEmpty())
        gradientFiles.forEach { assertTrue(it, File("src/main/res/drawable/$it").readText().contains("<gradient")) }
    }

    @Test
    fun `sans accent de pochette le bouton lecture prend la signature`() {
        assertTrue(WidgetColors.usesSignature(0, 0))
        assertTrue(!WidgetColors.usesSignature(Color(0xFF2266AA).toArgb(), 0))
        assertTrue(!WidgetColors.usesSignature(0, Color(0xFF2266AA).toArgb()))
        // L'icône encre tient 4,5:1 sur chaque couleur du dégradé du bouton.
        listOf(Color(0xFFFFB05C), Color(0xFFFF6A5E), Color(0xFFFF4F8B)).forEach {
            assertTrue(AccentResolver.contrast(WidgetColors.onSignature, it) >= 4.5)
        }
    }
}
