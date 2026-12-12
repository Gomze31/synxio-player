package fr.synxio.player.store

/**
 * Fonctions de la distribution github : tout le comportement historique.
 *
 * Même nom qualifié dans chaque saveur (`src/github`, `src/play`) : le code de `main` lit
 * ces constantes, R8 retire les branches mortes de la saveur play.
 */
object StoreFeatures {
    const val STORE: String = "github"
    /** Mises à jour depuis les releases GitHub (et REQUEST_INSTALL_PACKAGES). */
    const val SELF_UPDATE: Boolean = true
    /** Téléchargement audio par yt-dlp. */
    const val YTDLP_DOWNLOAD: Boolean = true
    /** Statut d'activité Discord par la passerelle (jeton utilisateur). */
    const val DISCORD_RPC: Boolean = true
    /** Autorisation READ_MEDIA_IMAGES pour les pochettes des dossiers. */
    const val BROAD_IMAGE_ACCESS: Boolean = true
    /** Découpe d'un morceau par le FFmpeg de youtubedl-android. */
    const val TRIM: Boolean = true
}
