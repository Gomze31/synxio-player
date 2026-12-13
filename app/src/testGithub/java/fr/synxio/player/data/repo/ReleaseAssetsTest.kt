package fr.synxio.player.data.repo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReleaseAssetsTest {
    private fun asset(name: String) = ReleaseAsset(name, "https://example.invalid/$name", 1L)

    // Ordre de publication du workflow : universel d'abord, puis les APK par processeur et la montre.
    private val release72 = listOf(
        asset("synxio-player-v7.2.0.apk"),
        asset("synxio-player-v7.2.0-arm64-v8a.apk"),
        asset("synxio-player-v7.2.0-armeabi-v7a.apk"),
        asset("synxio-player-v7.2.0-x86.apk"),
        asset("synxio-player-v7.2.0-x86_64.apk"),
        asset("synxio-player-wear-v7.2.0.apk"),
    )

    @Test
    fun `un telephone arm64 prend l'APK arm64`() {
        val picked = ReleaseAssets.pick(release72, listOf("arm64-v8a", "armeabi-v7a", "armeabi"))
        assertEquals("synxio-player-v7.2.0-arm64-v8a.apk", picked?.name)
    }

    @Test
    fun `un telephone 32 bits prend l'APK armeabi-v7a`() {
        assertEquals(
            "synxio-player-v7.2.0-armeabi-v7a.apk",
            ReleaseAssets.pick(release72, listOf("armeabi-v7a", "armeabi"))?.name,
        )
    }

    @Test
    fun `x86 ne confond pas x86 et x86_64`() {
        assertEquals("synxio-player-v7.2.0-x86.apk", ReleaseAssets.pick(release72, listOf("x86"))?.name)
        assertEquals("synxio-player-v7.2.0-x86_64.apk", ReleaseAssets.pick(release72, listOf("x86_64", "x86"))?.name)
    }

    @Test
    fun `processeur inconnu prend l'universel`() {
        assertEquals("synxio-player-v7.2.0.apk", ReleaseAssets.pick(release72, listOf("riscv64"))?.name)
    }

    @Test
    fun `release d'avant la 7_2 sans APK par processeur prend l'universel, jamais la montre`() {
        val release71 = listOf(asset("synxio-player-wear-v7.1.0.apk"), asset("synxio-player-v7.1.0.apk"))
        assertEquals("synxio-player-v7.1.0.apk", ReleaseAssets.pick(release71, listOf("arm64-v8a"))?.name)
    }

    @Test
    fun `sans APK utilisable rien n'est propose`() {
        val onlyOthers = listOf(asset("synxio-player-wear-v7.2.0.apk"), asset("notes.txt"), asset("synxio-player-v7.2.0-x86.apk"))
        assertNull(ReleaseAssets.pick(onlyOthers, listOf("arm64-v8a")))
    }
}
