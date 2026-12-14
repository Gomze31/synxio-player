# FFmpeg et FFprobe pour Synxio

Les huit exécutables PIE ciblent Android 9 ou ultérieur (API 28). Les deux outils sont livrés dans la variante GitHub sous les noms libffmpeg.so et libffprobe.so que le chargeur Android installe dans nativeLibraryDir. Ils ne dépendent à l’exécution que de libc et libm du système. La variante Play ne les utilise pas.

## Sources de la compilation

| Projet | Version | Fonction | Licence |
| --- | --- | --- | --- |
| [FFmpeg](https://ffmpeg.org/releases/ffmpeg-7.1.1.tar.xz) | 7.1.1 | FFmpeg et FFprobe | GPL 3 ou ultérieure avec les options retenues |
| [LAME](https://www.mp3dev.org/) | 3.100 | Encodage MP3 | GNU Library GPL 2 ou ultérieure |
| [OpenSSL](https://github.com/openssl/openssl/releases/tag/openssl-3.5.10) | 3.5.10 | HTTPS | Apache 2.0 |
| [zlib](https://github.com/madler/zlib/releases/tag/v1.4) | 1.4 | Compression | zlib |

Les empreintes SHA-256 sont dans SHA256SUMS. Les archives de référence correspondent à la [recette FFmpeg](https://github.com/termux/termux-packages/blob/de5f604e60ba4a9d0d989c8d56e0c307fe6e3a0c/packages/ffmpeg/build.sh), à celle de [LAME](https://github.com/termux/termux-packages/blob/de5f604e60ba4a9d0d989c8d56e0c307fe6e3a0c/packages/libmp3lame/build.sh) et aux archives publiées par OpenSSL et zlib. LAME est récupéré sur le miroir Debian. Aucun correctif Termux n’est appliqué. Les sources sont extraites sans modification.

La liste des encodeurs est limitée à MP3, AAC, FLAC, PCM 16 bits, JPEG et PNG. Les décodeurs natifs et la copie de flux restent disponibles. Les encodeurs vidéo externes x264 et x265 sont absents. La compilation de LAME pour i686 fixe le réglage du CPU à generic. Seule l’architecture x86 32 bits désactive tout assembleur FFmpeg pour éviter les relocations absolues MMX. Le profil de compilation est défini dans build.sh.

## Recompiler depuis les sources

Depuis la racine du dépôt ou du ZIP des sources FFmpeg, utiliser Linux x86_64, Ubuntu 24.04, Bash, Node.js 20 ou ultérieur, GCC, GNU Make, Perl, pkg-config, curl, tar, xz, un JDK 21 et le SDK Android. Définir ANDROID_HOME puis installer le NDK avec `sdkmanager "ndk;29.0.14206865"`. Les scripts vérifient les archives avant toute compilation. Le ZIP contient les quatre archives sous upstream, les licences et les rapports par architecture. Dans un clone Git, les archives sont téléchargées si nécessaire.

```bash
set -e
for abi in arm64-v8a armeabi-v7a x86 x86_64; do
  if test -d upstream; then
    mkdir -p "build/native/$abi/sources"
    cp upstream/*.tar.* "build/native/$abi/sources/"
  fi
  bash native/build.sh "$abi"
done
node native/stage.cjs
```

La commande finale contrôle les condensats des quatre entrées, la classe ELF, l’architecture, l’interpréteur, les segments alignés sur 16 Kio, la liaison et les empreintes des huit sorties. Les archives compressées sont placées dans build/ffmpeg. Si la compilation se fait en dehors du dépôt, copier build/ffmpeg dans le répertoire build du projet Android de la même révision. Gradle vérifie les empreintes de nouveau à l’extraction.

Pour modifier LAME ou une autre bibliothèque, remplacer son archive, mettre à jour son empreinte en conservant les notices et indiquer les modifications. Reconstruire les quatre cibles dans un dossier de travail propre. Pour un dérivé volontaire, après examen des changements, régénérer les empreintes avec `node native/stage.cjs build/native --record` et reporter native/binaries.sha256 dans le projet de destination. Ne pas accepter automatiquement une différence inattendue. Lier à nouveau l’application avec `./gradlew :app:assembleGithubDebug`. La clé privée du distributeur n’est pas nécessaire.

## Utiliser les compilations vérifiées

Sur Windows, macOS ou Linux avec GitHub CLI authentifié, Node et tar avec prise en charge xz, télécharger les quatre artefacts d’un même workflow réussi pour cette recette. La référence ci-dessous désigne les quatre compilations natives du 14 décembre 2026 réalisées avant la mise à jour des empreintes i686. Leur disponibilité dépend de la rétention des artefacts.

```sh
gh run download 49298115827 --repo Gomze31/synxio-player --pattern "ffmpeg-*" --dir build/native
node native/stage.cjs
```

Utiliser un dossier de destination vide. En cas d’expiration, prendre un nouveau run de la même recette ou reconstruire. Un mauvais condensat arrête la préparation. Après `./gradlew clean`, refaire la préparation car build est un répertoire généré.

## Vérification et diffusion

Le contrôle CheckNotices.java compare chaque fichier natif présent dans les APK aux empreintes révisées, refuse l’ancien conteneur libffmpeg.zip.so et vérifie l’absence des outils dans Play. Le test smoke.sh vérifie les mêmes empreintes x86_64 que le contrôle de l’APK et utilise deux secondes de silence sur un émulateur isolé pour vérifier encodage, découpe sans réencodage, durée et métadonnées.

Dans le dépôt complet, `node native/pack.cjs` produit build/distribution/github/synxio-ffmpeg-source.zip. Distribuer cette archive avec les exécutables et les instructions de reconstruction. Le reste de la chaîne de téléchargement, dont Python, QuickJS et yt-dlp, garde son propre contrôle de provenance. Aucun de ces scripts ne signe ni ne publie de release.
