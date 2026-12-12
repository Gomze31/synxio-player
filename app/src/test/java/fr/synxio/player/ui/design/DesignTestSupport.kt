package fr.synxio.player.ui.design

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.CalmThemeMode
import org.robolectric.RuntimeEnvironment

/** Rend [content] sous le thème Calme clair, animations réduites. */
fun ComposeContentTestRule.setCalm(content: @Composable () -> Unit) {
    setContent { CalmTheme(CalmThemeMode.LIGHT, null, true) { content() } }
}

/** Chaîne de ressource dans la langue de l'environnement de test. */
fun str(@StringRes id: Int, vararg args: Any): String = RuntimeEnvironment.getApplication().getString(id, *args)

fun androidx.compose.ui.test.SemanticsNodeInteraction.assertDoesNotExistCompat() =
    assertDoesNotExist()
