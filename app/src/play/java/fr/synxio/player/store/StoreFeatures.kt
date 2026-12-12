package fr.synxio.player.store

/**
 * Fonctions de la distribution Play Store : sans ce que sa politique interdit.
 *
 * Même nom qualifié dans chaque saveur (`src/github`, `src/play`) : voir la version github.
 */
object StoreFeatures {
    const val STORE: String = "play"
    /** Une app Play ne se met pas à jour hors du Play Store. */
    const val SELF_UPDATE: Boolean = false
    /** Téléchargement depuis YouTube interdit. */
    const val YTDLP_DOWNLOAD: Boolean = false
    /** Jeton utilisateur Discord non officiel : retiré, le webhook reste. */
    const val DISCORD_RPC: Boolean = false
    /** Politique photos : choix d'image par le sélecteur système. */
    const val BROAD_IMAGE_ACCESS: Boolean = false
    /** La découpe utilise le FFmpeg de youtubedl-android, absent de cette saveur. */
    const val TRIM: Boolean = false
}
