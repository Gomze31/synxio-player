package fr.synxio.player.store

import fr.synxio.player.BuildConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/** La saveur play retire tout ce que la politique du Play Store interdit. */
class StoreFeaturesPlayTest {

    @Test
    fun `saveur play - les fonctions hors Play sont coupees`() {
        assertEquals("play", StoreFeatures.STORE)
        assertEquals("play", BuildConfig.STORE)
        assertFalse(StoreFeatures.SELF_UPDATE)
        assertFalse(StoreFeatures.YTDLP_DOWNLOAD)
        assertFalse(StoreFeatures.DISCORD_RPC)
        assertFalse(StoreFeatures.BROAD_IMAGE_ACCESS)
        assertFalse(StoreFeatures.TRIM)
    }
}
