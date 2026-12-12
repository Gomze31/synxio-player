package fr.synxio.player.store

import fr.synxio.player.BuildConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** La saveur github garde tout le comportement historique. */
class StoreFeaturesGithubTest {

    @Test
    fun `saveur github - toutes les fonctions hors Play sont actives`() {
        assertEquals("github", StoreFeatures.STORE)
        assertEquals("github", BuildConfig.STORE)
        assertTrue(StoreFeatures.SELF_UPDATE)
        assertTrue(StoreFeatures.YTDLP_DOWNLOAD)
        assertTrue(StoreFeatures.DISCORD_RPC)
        assertTrue(StoreFeatures.BROAD_IMAGE_ACCESS)
        assertTrue(StoreFeatures.TRIM)
    }
}
