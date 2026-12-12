package fr.synxio.player.ui.design

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ProgressTest {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun progressSlider_expose_sa_valeur_et_une_cible_de_48dp() {
        rule.setCalm { ProgressSlider(value = 0.25f, onValueChange = {}, contentDescription = "Position") }
        val node = rule.onNodeWithContentDescription("Position").assertHeightIsAtLeast(48.dp)
        val info = node.fetchSemanticsNode().config[SemanticsProperties.ProgressBarRangeInfo]
        assertEquals(0.25f, info.current, 0.001f)
    }

    @Test
    fun progressSlider_a_un_libelle_par_defaut_et_une_valeur_lisible() {
        rule.setCalm { ProgressSlider(value = 0.5f, onValueChange = {}, valueDescription = "1:00 sur 2:00") }
        val cfg = rule.onNodeWithContentDescription(str(fr.synxio.player.R.string.design_progress))
            .fetchSemanticsNode().config
        assertEquals("1:00 sur 2:00", cfg[SemanticsProperties.StateDescription])
    }

    @Test
    fun progressSlider_relaie_les_deplacements() {
        var value = 0f
        rule.setCalm { ProgressSlider(value = value, onValueChange = { value = it }, contentDescription = "Position") }
        rule.onNodeWithContentDescription("Position")
            .performSemanticsAction(SemanticsActions.SetProgress) { it(0.75f) }
        assertEquals(0.75f, value, 0.001f)
    }
}
