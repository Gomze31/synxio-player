package fr.synxio.player.data.repo

/** Un fichier attaché à une release GitHub. */
data class ReleaseAsset(val name: String, val url: String, val size: Long)

/**
 * Choix de l'APK à télécharger parmi les fichiers d'une release.
 *
 * Depuis la 7.2, une release porte un APK par processeur (`synxio-player-v7.2.0-arm64-v8a.apk`,
 * ~75 Mo) en plus de l'universel (`synxio-player-v7.2.0.apk`, ~235 Mo) et de l'APK de la montre.
 * On prend l'APK du premier processeur que l'appareil sait exécuter, dans son ordre de
 * préférence (`Build.SUPPORTED_ABIS`), sinon l'universel. Jamais l'APK de la montre.
 *
 * Les versions jusqu'à la 7.1 prennent le premier `.apk` de la liste : le workflow de release
 * publie donc l'universel avant les autres fichiers.
 */
object ReleaseAssets {
    /** Processeurs publiés en APK séparés ; même liste que `releaseAbis` dans app/build.gradle.kts. */
    val ABIS = listOf("arm64-v8a", "armeabi-v7a", "x86_64", "x86")

    fun pick(assets: List<ReleaseAsset>, deviceAbis: List<String>): ReleaseAsset? {
        val phone = assets.filter {
            it.name.endsWith(".apk", ignoreCase = true) && !it.name.contains("wear", ignoreCase = true)
        }
        for (abi in deviceAbis) {
            phone.firstOrNull { it.name.endsWith("-$abi.apk", ignoreCase = true) }?.let { return it }
        }
        return phone.firstOrNull { asset -> ABIS.none { asset.name.endsWith("-$it.apk", ignoreCase = true) } }
    }
}
