# Reconstruire Synxio avec une bibliothèque modifiée

## Accès aux licences et aux sources

Dans **Toi → À propos → Licences et sources**, les textes sont lisibles hors ligne. Les boutons d’enregistrement utilisent le sélecteur de documents Android. Les archives sont aussi dans les dossiers assets du projet. Les liens externes renvoient aux révisions amont. Pour une version publiée, conserver le ZIP du projet joint aux binaires de cette version.

| Composant | Conditions et mentions | Sources |
| --- | --- | --- |
| Synxio Player | [MIT](../LICENSE), © 2026 Synxio Player Contributors | ZIP du commit, scripts Gradle inclus |
| jaudiotagger 2.3.15 | © 2015 Paul Taylor, [LGPL 2.1 ou ultérieure](../app/src/main/assets/licenses/LGPL-2.1.txt) | [Sources compilables et POM](../app/src/main/assets/licenses/jaudiotagger-2.3.15.zip), [révision exacte](https://github.com/Adonai/jaudiotagger/tree/fd92746a9f1e9171259fca72feda7b537f0c1b2f) |
| youtubedl-android 0.18.1, modules common et library | [GPL 3](../app/src/github/assets/licenses/GPL-3.0.txt), distribution GitHub | [Code des modules et recettes amont](../app/src/github/assets/licenses/youtubedl-android-0.18.1.zip), [révision exacte](https://github.com/yausername/youtubedl-android/tree/d725d5c9a18c3a99a13ee0308bf78275dc310760) |
| FFmpeg et FFprobe 7.1.1 | © 2000–2025 The FFmpeg developers, compilation GPL 3 ou ultérieure | [Base amont 7.1.1](https://ffmpeg.org/releases/ffmpeg-7.1.1.tar.xz), [recette Android et dépendances](../native/README.md) |

La licence MIT couvre les contributions propres au projet. La redistribution de la combinaison GitHub qui lie les modules GPL demande une revue au titre de la GPL 3, y compris de la compatibilité des autres SDK. Les textes d’origine demeurent applicables. Les logiciels sont fournis sans garantie dans les limites prévues par leurs licences. La modification pour usage personnel et la rétro-ingénierie pour déboguer ces modifications sont autorisées.

## Remplacer jaudiotagger

Les sources de Synxio et la bibliothèque sont fournies séparément pour permettre une nouvelle liaison avant D8 ou R8, selon la section 6 de la LGPL 2.1. Le JAR habituel provient de JitPack. Les archives embarquent le code amont sans modification par Synxio. La bibliothèque modifiée peut être recompilée puis intégrée sans la clé de publication.

Préparer un JDK 21, Node.js 20 ou ultérieur, le SDK Android 37.2 et les variables JAVA_HOME et ANDROID_HOME. Décompresser le ZIP Synxio de la version concernée. Exécuter depuis sa racine dans un répertoire de travail sans clé privée.

```sh
node scripts/rebuild-tagger.cjs --extract
curl -fL https://repo.maven.apache.org/maven2/com/squareup/okio/okio/1.17.3/okio-1.17.3.jar -o build/relink/okio-1.17.3.jar
```

Sous Windows, utiliser curl.exe. Modifier ensuite les fichiers Java dans `build/relink/jaudiotagger-2.3.15/src`. L’extraction ne remplace jamais ce dossier s’il existe. La compilation vérifie le condensat d’Okio et utilise la cible Java 8 du POM amont. Le JDK affiche des avertissements d’obsolescence liés à cette version de la bibliothèque.

```sh
node scripts/rebuild-tagger.cjs --compile
./gradlew -Psynxio.jaudiotaggerJar=build/relink/jaudiotagger.jar :app:assemblePlayDebug
```

Sous Windows, utiliser `.\gradlew.bat "-Psynxio.jaudiotaggerJar=build/relink/jaudiotagger.jar" :app:assemblePlayDebug`. Pour une installation de développement GitHub, remplacer la tâche par `:app:assembleGithubDebug`. Un autre JAR compatible peut être indiqué avec un chemin absolu. Retirer la propriété pour revenir au JAR habituel. Les APK sont dans `app/build/outputs/apk/<variante>/debug/`.

L’identifiant de développement est `fr.synxio.player.debug`. Il cohabite avec l’application publique. Les variantes Debug partagent cet identifiant. Utiliser un profil de test pour éviter de remplacer des données de développement. Une signature de développement ne remplace pas une installation signée pour diffusion.

Pour redistribuer une modification, fournir ses sources exactes, sa date et les mentions nécessaires. Une substitution locale du JAR ne réécrit pas le ZIP officiel embarqué. Mettre à jour ce ZIP, les empreintes, la documentation et les éventuelles conditions de distribution avant de partager un dérivé.

## Périmètre FFmpeg

Avant de compiler la variante GitHub, suivre [la procédure native](../native/README.md). Synxio compile FFmpeg 7.1.1, LAME 3.100, zlib 1.4 et OpenSSL 3.5.10 depuis les [quatre sources contrôlées](../native/SHA256SUMS). Le ZIP synxio-ffmpeg-source.zip contient ces archives sans modification, les scripts, les licences et les rapports par ABI. Les deux programmes utilisent uniquement libc et libm du système au chargement. Les options retenues autorisent la reconstruction de l’ensemble avec une bibliothèque modifiée.

L’[ancien relevé](ffmpeg-0.18.1.json) concerne exclusivement les douze fichiers de l’AAR retiré. Il reste dans le dépôt pour identifier les versions passées. Le nouveau profil n’utilise aucun des paquets natifs Termux ni les encodeurs vidéo externes. Le moteur de téléchargement et ses dépendances Python et QuickJS relèvent d’un audit distinct.

## Préparer une diffusion

- Le job CI contrôle les textes et les ZIP dans les deux APK. Il met à disposition uniquement le Debug Play avec le ZIP du projet, qui contient les sources de jaudiotagger et les scripts de reconstruction. Joindre également ces éléments à toute diffusion Play, avec accès gratuit durable depuis la page de téléchargement.
- Pour GitHub, le workflow vérifie les sources avant la lecture des clés. Après revue, enregistrer dans `distribution/native-sources.json` les champs `url` (ZIP HTTPS public direct sans redirection), `sha256`, `catalogSha256`, `binariesSha256` et `review` (référence de la revue de correspondance). Les deux empreintes du dépôt portent respectivement sur gradle/libs.versions.toml et native/binaries.sha256 en UTF-8 et LF sans blancs aux extrémités. Versionner ce dossier de preuve avec le code. Aucune attestation fictive n’est fournie.
- Le ZIP complémentaire à celui de FFmpeg doit contenir BUILD.md et les dossiers python, quickjs, yt-dlp, dependencies, scripts et licenses. Le contrôle automatique vérifie le téléchargement, la structure et les condensats. La revue humaine établit la correspondance avec les binaires. Maintenir les sources accessibles gratuitement au même endroit et aussi longtemps que les binaires.
- Vérifier les sources sans signer ni publier avec `node scripts/prepare-distribution.cjs github` ou `node scripts/prepare-distribution.cjs play`. La commande archive le commit HEAD. Contrôler les APK depuis la racine avec `java scripts/CheckNotices.java github chemin.apk` ou `java scripts/CheckNotices.java play chemin.aab`.

Consulter les sections 5 et 6 de la GPL 3 et la section 6 de la LGPL 2.1 dans les textes embarqués. Voir aussi les [conditions de compilation FFmpeg](https://ffmpeg.org/legal.html).
