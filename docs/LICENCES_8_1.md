# Synxio 8.1 · Licences des composants

Revue du 14 décembre 2026. La [licence MIT](../LICENSE) décrit le code propre du projet. Les conditions des composants intégrés doivent être examinées pour chaque paquet distribué. Ce contrôle technique laisse la diffusion en attente.

## Périmètre et méthode

Le [registre](dependencies-8.1.0.csv) couvre les 760 entrées Maven de production, soit 360 coordonnées distinctes. Les mêmes composants peuvent apparaître dans plusieurs variantes. Une ligne représente un composant du graphe résolu, y compris les plateformes et les métadonnées. Le champ Source pointe vers le POM contenant la déclaration, éventuellement hérité du parent.

| Graphe de production | Entrées | Modules youtubedl-android | jaudiotagger |
| --- | ---: | ---: | ---: |
| GitHub | 301 | 3 | 1 |
| Play | 291 | 0 | 1 |
| Wear | 168 | 0 | 0 |

Les POM indiquent 708 entrées Apache 2.0, 14 MIT, 7 BSD à trois clauses, 18 sous conditions Android SDK, 8 sous conditions ML Kit, 3 GPL et 2 LGPL. Les libellés complets sont conservés dans le registre. Aucun libellé ne manque. Les outils de compilation, bibliothèques de test et téléchargements effectués après installation sont hors du graphe.

## Vérification ciblée des archives

- Les trois AAR 0.18.1 de la variante GitHub déclarent la GPL version 3. La [licence du tag amont](https://github.com/yausername/youtubedl-android/blob/0.18.1/LICENSE) est cohérente avec les POM. Le module library inclut yt-dlp 2025.11.12 selon son fichier version.py, Python et QuickJS. La licence du module agrégateur ne décrit pas à elle seule chaque fichier imbriqué.
- Pour chaque ABI arm64-v8a, armeabi-v7a, x86 et x86_64, l’archive libffmpeg.zip.so contient libavutil.so.59.39.100. Les chaînes de ce binaire indiquent GPL version 3 ou ultérieure, --enable-gpl, --enable-version3, --enable-libx264 et --enable-libx265. La chaîne --enable-nonfree est absente dans les quatre fichiers examinés. Le [guide FFmpeg](https://ffmpeg.org/legal.html) explique l’importance des options de compilation. Cette inspection ne garantit pas la provenance de tous les binaires.
- Le POM incorporé dans jaudiotagger-2.3.15.jar et le [texte de licence du commit amont](https://github.com/Adonai/jaudiotagger/blob/fd92746a9f1e9171259fca72feda7b537f0c1b2f/license.txt) identifient la LGPL 2.1 ou ultérieure. Le composant est présent sur les deux variantes du téléphone.
- Les conditions [ML Kit](https://developers.google.com/ml-kit/terms) et [Android SDK](https://developer.android.com/studio/terms) sont à examiner séparément, notamment pour le téléchargement des modèles. Les fichiers OFL et de marque de Google Sans Flex sont présents dans [les assets Android](../app/src/main/assets/licenses).

### Empreintes SHA-256 relevées

| Fichier | SHA-256 |
| --- | --- |
| common-0.18.1.aar | `e0c0530bdbdf203e1598e900085d3582e27360731872872f3a67f23a9b24c0b5` |
| ffmpeg-0.18.1.aar | `0a87ffa6cf912b0fe76c1a99b9107f543ee2f247935fae2c71f0822eb7bc5f49` |
| library-0.18.1.aar | `579b5fb480892b1abc2b218c2089699d52759cc8d7ba256bf876453f0365faef` |
| jaudiotagger-2.3.15.jar | `f980dca81d80e40c1c179da669f81c60c8e1844a49fabdb0416848b87f1f995b` |

## Mise en œuvre dans Synxio

Les deux variantes du téléphone proposent les textes hors ligne et l’export des sources de jaudiotagger. La variante GitHub ajoute la GPL 3 et les sources des modules Android de youtubedl-android. Le [guide de reconstruction](RELINK.md) décrit le remplacement de la bibliothèque, le contrôle du contenu des APK et les sources qui doivent accompagner les binaires. Le [relevé FFmpeg](ffmpeg-0.18.1.json) couvre les douze fichiers natifs du module ffmpeg.

La CI joint les sources du projet à l’APK de test Play. Elle continue à construire et à vérifier GitHub sans diffuser son APK tant que la correspondance des sources natives reste ouverte. Le workflow de diffusion vérifie cette condition avant de lire les clés de signature.

## Avant toute distribution

1. Rapprocher les versions natives des sources exactes, correctifs, recettes de compilation et notices. Préparer les sources correspondantes et vérifier les modalités de redistribution de la variante GitHub au regard de la GPL. Vérifier les éléments embarqués dans les archives Python et les dépendances de FFmpeg séparément.
2. Vérifier les paquets finaux après R8. Le mécanisme de remplacement substitue le JAR avant compilation et optimisation. Maintenir les sources de la version distribuée accessibles avec ses binaires.
3. Vérifier les notices présentes dans les paquets finaux après exclusion des fichiers META-INF. Contrôler les mentions d’attribution et les conditions des SDK. La validation de ces obligations pour une diffusion binaire reste ouverte.

## Reproduire le registre

Depuis la racine avec JDK 21 et Node.js 20 ou ultérieur, utiliser un environnement sans clé de signature.

```sh
./gradlew -Psynxio.unsigned=true -I scripts/release-inventory.gradle :app:signatureInventory :wear:signatureInventory
node scripts/audit-licenses.cjs
git diff --no-index --ignore-space-at-eol docs/dependencies-8.1.0.csv build/reports/dependencies/licenses.csv
```

Le script lit le cache Gradle ou interroge les dépôts Maven en HTTPS, sans jeton. Il s’arrête si un libellé manque. Examiner chaque différence avant de modifier le registre. Les empreintes et les options de FFmpeg proviennent d’une inspection séparée des archives sans exécution des binaires.
