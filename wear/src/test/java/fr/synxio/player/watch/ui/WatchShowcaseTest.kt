package fr.synxio.player.watch.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.wear.compose.material3.AppScaffold
import fr.synxio.player.watch.ui.theme.WatchTheme
import fr.synxio.player.wear.protocol.WearState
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
@Config(sdk = [36], qualifiers = "fr-w216dp-h216dp-round-watch-xhdpi")
class WatchShowcaseTest {
    @get:Rule val rule = createComposeRule()

    @Test fun active() = capture("watch")
    @Test fun ambient() = capture("watch-ambient")
    @Test fun disconnected() = capture("watch-offline")
    @Test fun launch() = capture("watch-launch")
    @Test @Config(qualifiers = "fr-w240dp-h240dp-round-watch-xhdpi")
    fun large() = capture("watch-wide")

    private fun capture(name: String) {
        assumeTrue(System.getProperty("synxio.screenshots") == "true")
        val item = WearState(mediaId = "1", title = "Les Nuits Claires", artist = "Marine Oslo",
            durationMs = 225000, positionMs = 82000, hasNext = true)
        rule.setContent {
            CompositionLocalProvider(LocalAmbient provides (name == "watch-ambient")) {
                WatchTheme(0) {
                    AppScaffold(timeText = {}) {
                        when (name) {
                            "watch-offline" -> DisconnectedScreen(PlayerUiState.PhoneUnreachable) {}
                            "watch-launch" -> LaunchScreen {}
                            else -> PlayerScreen(
                                PlayerUiState.Playing(item, false, true, 0.6f, false),
                                null, null, {}, {}, {}, {}, {}, { 0L },
                            )
                        }
                    }
                }
            }
        }
        rule.waitForIdle()
        val out = (System.getenv("SYNXIO_GALLERY")?.let { File(it, "fr") } ?: File("build/design-audit")).apply { mkdirs() }
        File(out, "$name-dark.png").outputStream().use {
            rule.onRoot().captureToImage().asAndroidBitmap().compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
