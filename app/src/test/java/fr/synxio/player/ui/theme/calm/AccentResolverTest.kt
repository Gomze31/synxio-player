package fr.synxio.player.ui.theme.calm

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AccentResolverTest {
    private val jaunePale = Color(0xFFFFF59D)
    private val bleuNuit = Color(0xFF0D1B4C)
    private val fonds = listOf(
        "clair" to CalmPalettes.Light.background,
        "sombre" to CalmPalettes.Dark.background,
        "noir" to CalmPalettes.Black.background,
    )

    @Test
    fun contraste_noir_blanc_vaut_21() {
        assertEquals(21.0, AccentResolver.contrast(Color.Black, Color.White), 0.01)
    }

    @Test
    fun contraste_est_symetrique_et_vaut_1_pour_deux_couleurs_identiques() {
        val a = Color(0xFFD54326)
        val b = Color(0xFF121212)
        assertEquals(AccentResolver.contrast(a, b), AccentResolver.contrast(b, a), 1e-9)
        assertEquals(1.0, AccentResolver.contrast(a, a), 1e-9)
    }

    @Test
    fun resolve_atteint_3_pour_les_graines_difficiles_sur_tous_les_fonds() {
        for (seed in listOf(jaunePale, bleuNuit)) for ((nom, fond) in fonds) {
            val c = AccentResolver.contrast(AccentResolver.resolve(seed, fond), fond)
            assertTrue("seed $seed sur $nom = $c", c >= 3.0)
        }
    }

    @Test
    fun resolve_garde_une_graine_deja_assez_contrastee() {
        val vermillon = Color(0xFFD54326)
        assertEquals(vermillon, AccentResolver.resolve(vermillon, CalmPalettes.Light.background))
    }

    @Test
    fun resolve_conserve_la_teinte() {
        val resolu = AccentResolver.resolve(jaunePale, CalmPalettes.Light.background)
        // Jaune assombri : rouge et vert restent supérieurs au bleu.
        assertTrue(resolu.red > resolu.blue && resolu.green > resolu.blue)
    }

    @Test
    fun resolve_assombrit_sur_fond_clair_et_eclaircit_sur_fond_sombre() {
        val surClair = AccentResolver.resolve(jaunePale, CalmPalettes.Light.background)
        val surSombre = AccentResolver.resolve(bleuNuit, CalmPalettes.Dark.background)
        assertTrue(surClair.luminanceApprox() < jaunePale.luminanceApprox())
        assertTrue(surSombre.luminanceApprox() > bleuNuit.luminanceApprox())
    }

    @Test
    fun resolve_gere_blanc_noir_et_gris_sans_teinte() {
        for (seed in listOf(Color.White, Color.Black, Color(0xFF808080))) for ((nom, fond) in fonds) {
            val c = AccentResolver.contrast(AccentResolver.resolve(seed, fond), fond)
            assertTrue("seed $seed sur $nom = $c", c >= 3.0)
        }
    }

    @Test
    fun onAccent_atteint_4_5_pour_les_douze_accents_fixes() {
        CalmPalettes.FixedAccents.forEachIndexed { i, (clair, sombre) ->
            for (accent in listOf(clair, sombre)) {
                val c = AccentResolver.contrast(AccentResolver.onAccent(accent), accent)
                assertTrue("accent fixe $i ($accent) = $c", c >= 4.5)
            }
        }
    }

    @Test
    fun onAccent_prefere_le_blanc_sur_fond_fonce_et_l_encre_sur_fond_clair() {
        assertEquals(Color.White, AccentResolver.onAccent(bleuNuit))
        assertEquals(Color(0xFF1A1918), AccentResolver.onAccent(jaunePale))
    }

    @Test
    fun onAccent_de_l_indigo_clair_par_defaut_est_blanc() {
        assertEquals(Color.White, AccentResolver.onAccent(CalmPalettes.Light.accent))
        assertEquals(Color.White, AccentResolver.onAccent(CalmPalettes.EmberLight))
    }

    @Test
    fun onAccent_retombe_sur_noir_quand_ni_blanc_ni_encre_ne_passent() {
        // Teinte moyenne : blanc et encre restent sous 4,5:1.
        assertEquals(Color.Black, AccentResolver.onAccent(Color(0xFFD9482B)))
    }

    @Test
    fun la_signature_synxio_est_le_premier_accent_fixe() {
        assertEquals(Color(0xFF4542AC), CalmPalettes.FixedAccents.first().first)
        assertEquals(Color(0xFF22D3EE), CalmPalettes.FixedAccents.first().second)
        assertEquals(OndeSeed, CalmPalettes.FixedAccents.first().second)
    }

    private fun Color.luminanceApprox() = 0.2126 * red + 0.7152 * green + 0.0722 * blue
}
