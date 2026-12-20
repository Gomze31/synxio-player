package fr.synxio.player.data.repo

import org.junit.Assert.*
import org.junit.Test

class UpdateVersionTest {
    @Test fun orderAndPromotion() {
        val versions = listOf("8.4.0", "8.5.0-dev.42", "8.5.0-beta.2", "8.5.0-beta.11", "8.5.0", "8.10.0")
        assertTrue(versions.map(::versionRank).zipWithNext().all { (a, b) -> a < b })
        assertFalse(allowedUpdate("stable", "8.5.0-beta.1"))
        assertFalse(allowedUpdate("beta", "8.5.0-dev.9"))
        assertTrue(allowedUpdate("beta", "8.5.0"))
        assertTrue(allowedUpdate("dev", "8.5.0-beta.1"))
        listOf("8.5", "8.5.0-dev.0", "8.5.0-beta.100000", "8.5.0-rc.1", "08.5.0").forEach {
            assertFalse(allowedUpdate("dev", it))
        }
    }
}
