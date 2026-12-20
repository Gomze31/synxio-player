package fr.synxio.player.data.repo

private val versionFormat = Regex("""(0|[1-9]\d{0,2})\.(0|[1-9]\d{0,2})\.(0|[1-9]\d{0,2})(?:-(beta|dev)\.([1-9]\d{0,4}))?""")

internal fun updateChannel(version: String): String =
    version.substringAfter('-', "stable").substringBefore('.')

internal fun allowedUpdate(channel: String, version: String): Boolean {
    if (versionRank(version) < 0) return false
    return when (updateChannel(version)) {
        "stable" -> true
        "beta" -> channel == "beta" || channel == "dev"
        else -> channel == "dev"
    }
}

// Ordre numérique X.Y.Z-dev.N < X.Y.Z-beta.N < X.Y.Z.
internal fun versionRank(version: String): Long {
    val (major, minor, patch, channel, number) = versionFormat.matchEntire(version)?.destructured ?: return -1
    val base = (major.toLong() * 1000 + minor.toLong()) * 1000 + patch.toLong()
    val stage = when (channel) {
        "dev" -> 0
        "beta" -> 100000
        else -> 200000
    }
    return base * 300000 + stage + (number.toLongOrNull() ?: 0L)
}
