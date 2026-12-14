package fr.synxio.player.showcase

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import fr.synxio.player.ui.screens.tools.*
import fr.synxio.player.ui.theme.calm.*
import java.io.File
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "fr-w411dp-h891dp-xhdpi")
class ShowcaseScreenshotsStoreTest {
    @get:Rule val rule = createComposeRule()

    @Test fun download() = capture("download") { DownloadScreen(DownloadState(), DownloadActions()) }
    @Test fun trim() = capture("trim") {
        TrimContent(TrimState("Les Nuits Claires", "Marine Oslo", null, TrimRange(10_000, 42_000, 225_000)), TrimActions())
    }

    private fun capture(name: String, content: @Composable () -> Unit) {
        assumeTrue(System.getProperty("synxio.screenshots") == "true")
        rule.setContent {
            SynxioCalmTheme(themeMode = CalmThemeMode.DARK, reduceAnimations = true) {
                Box(Modifier.fillMaxSize().background(CalmTheme.colors.background)) { content() }
            }
        }
        rule.waitForIdle()
        val out = File("build/design-audit").apply { mkdirs() }
        File(out, "$name-dark.png").outputStream().use {
            rule.onRoot().captureToImage().asAndroidBitmap().compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
