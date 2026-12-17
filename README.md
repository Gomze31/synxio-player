# 🎧 Synxio Player

> **[Synxio Player 8.4.0](docs/release-notes/v8.4.0.md)** — [Guide du design](SYNXIO_DESIGN_SYSTEM.md) · [Comparatif et audit](docs/SIGNATURE_AUDIT.md) · [Authentification](docs/AUTHENTIFICATION.md) · [Vérifications](docs/VERIFICATION_8_1.md) · [Journal](CHANGELOG.md) · [Licences des dépendances](docs/LICENCES_8_1.md). Les liens publics de téléchargement concernent la dernière version publiée.

<div align="center">

![GitHub Release](https://img.shields.io/github/v/release/Gomze31/synxio-player?color=4CAF50&logo=android&style=for-the-badge)
![Platform](https://img.shields.io/badge/Platform-Android%209%2B%20(API%2028%2B)-blue?style=for-the-badge&logo=android)
![Kotlin](https://img.shields.io/badge/Language-Kotlin%20%2F%20Compose-purple?style=for-the-badge&logo=kotlin)
![License](https://img.shields.io/badge/License-MIT-green?style=for-the-badge)
![Status](https://img.shields.io/badge/Status-Active-brightgreen?style=for-the-badge)

**Un lecteur de musique moderne, fluide et élégant pour Android.**  
*Sans publicité, sans pistage, sans compte : vos fichiers locaux et vos webradios préférées sublimés.*

[🌐 Page du projet](https://gomze31.github.io/synxio-player/) • [📥 Télécharger l'APK](https://github.com/Gomze31/synxio-player/releases/latest) • [✨ Fonctionnalités](#-fonctionnalités) • [📦 Deux distributions](#-deux-distributions) • [🚀 Démarrage](#-démarrage--compilation) • [🔒 Vie Privée](#-vie-privée--sécurité)

<img src="site/assets/screens/fr/home-dark.png" width="240" alt="Accueil">&nbsp;&nbsp;<img src="site/assets/screens/fr/library-dark.png" width="240" alt="Bibliothèque">&nbsp;&nbsp;<img src="site/assets/screens/fr/player-dark.png" width="240" alt="Lecteur">

---

</div>

## 🌟 Pourquoi Synxio Player ?

**Synxio Player** a été pensé pour offrir l'expérience d'écoute locale ultime sur Android. Conçu avec **Jetpack Compose** et propulsé par le moteur haute performance **Media3 (ExoPlayer)**, il combine l'interface **« Onde »** (glassmorphism et Material 3 Expressive : la pochette en cours, floutée, en fond, des couleurs tirées d'elle partout, du verre sur ce qui flotte, une progression qui ondule) et un ensemble complet d'outils pour audiophiles et mélomanes.

**Nouveautés de la 8.0** : nouvelle identité « Onde » (pochette floutée en fond, couleurs de la pochette sur tout le schéma, verre réel, onde de progression, bouton lecture qui change de forme, Google Sans Flex), réglage « Effets visuels » pour tout couper. Voir les [notes de version](docs/release-notes/v8.0.0.md) et le [système de design](docs/DESIGN_ONDE.md). La 7.0 avait refondu la navigation (quatre destinations, Réglages en sept pages) et ajouté la saveur Play Store ([notes 7.0](docs/release-notes/v7.0.0.md)).

---

## ✨ Fonctionnalités

### 🎵 Expérience Audio Haute Qualité
- **Moteur Media3 (ExoPlayer)** : Lecture continue et stable avec service d'avant-plan persistant.
- **Fondu réel à deux lecteurs** : Le titre suivant démarre sur un second lecteur pendant que le courant s'éteint (0 à 12 s, courbes Equal-power / Linéaire / Douce, calage sur la vraie fin du son) ; enchaînement gapless natif à 0 s.
- **Contrôle Précis du Son** : Réglage indépendant de la **vitesse** (0.5× à 2.5×) et de la **tonalité** (pitch).
- **Égaliseur & Effets** : Compatibilité avec l'égaliseur système, amplification des basses, spatialisation et gain audio.
- **Minuterie de Veille (Sleep Timer)** : Extinction programmée avec fondu audio doux, ou option « Terminer le morceau en cours ».
- **Gestion du Focus Audio** : Reprise intelligente au branchement Bluetooth et mise en pause automatique au débranchement.

### 🧠 Synxio comprend ta musique
- **Empreinte sonore** : BPM, tonalité (« la mineur », Camelot « 8A »), énergie et vrai début / vraie fin du son, calculés sur l'appareil, sans réseau ; visibles dans la fiche titre, utilisables dans les playlists à règles et les ambiances.
- **Mode Flow** : La file se réordonne pour que chaque titre enchaîne sur le précédent (tempo à l'octave près, roue de Camelot, énergie voisine), avec « Pourquoi ce titre » et un « Flow du jour » à l'accueil.
- **Course au tempo** : Le podomètre mesure ta cadence et la musique suit tes pas, titre d'avance au bon BPM, vitesse ajustée de 5 % au plus sans changer la hauteur.
- **Playlists décrites en français** : « une heure de rock calme des années 90 » devient une playlist (chips de ce qui est compris, lecture directe ou en Flow, enregistrement en playlist à règles) ; même analyseur pour Android Auto et l'Assistant.
- **Insights** : Heatmap de l'année en minutes écoutées, série de jours, horloge des heures, mois contre mois, tempo moyen et « premières fois ».

### 🎨 Interface « Onde » & Personnalisation
- **Pochette et verre** : la pochette en cours, floutée, remplit le lecteur, l'en-tête de l'Accueil, des albums et des playlists ; navigation et mini-lecteur en verre réel (Android 12+). Réglage « Effets visuels » pour revenir à des surfaces pleines.
- **Accent** : tiré de la pochette en cours (*Palette*), de Material You (Android 12+) ou choisi parmi huit teintes ; braise Synxio par défaut ; tout le schéma de couleurs en découle, en fondu, contrastes vérifiés.
- **Thèmes** : clair, sombre et **Noir AMOLED** (économie de batterie sur OLED), ou suivi du système.
- **Lecteur** : pochette en grand sur son environnement flouté, progression en onde, bouton lecture Material 3 Expressive qui change de forme, paroles et file dans le lecteur, deux colonnes sur tablette et en paysage.
- **« Réduire les animations »** : réglage ou animation système coupée, tout devient un fondu bref, l'onde se met à plat et la pochette se fige.
- **Police Google Sans Flex** (embarquée), cibles tactiles de 48 dp minimum, français et anglais.

### 🚗 Connectivité & Intégrations
- **🚗 Android Auto & Google Assistant** : Arborescence complète (Albums, Artistes, Playlists, Favoris) et contrôle vocal au volant.
- **📱 Widgets Écran d'Accueil** : deux widgets interactifs dans la même identité Lumen (bouton lecture au dégradé du logo), avec pochette et contrôles.
- **🎮 Discord** : publication du titre en cours dans un salon par webhook (toutes distributions) ; *Rich Presence* sur votre profil par le client Discord installé (distribution GitHub seulement).
- **📊 Scrobbling Last.fm et ListenBrainz** : Synchronisation de vos statistiques d'écoute, avec file d'attente hors ligne.
- **🌍 Français et anglais** : Interface entièrement traduite, langue au choix dans les réglages.
- **📱 Tablettes et paysage** : Rail de navigation, grilles adaptatives et lecteur en deux colonnes.

### 📚 Gestion Complète de la Bibliothèque
- **Bibliothèque instantanée** : Cache local des titres et synchronisation différentielle avec MediaStore (`GENERATION_MODIFIED`) : la bibliothèque s'affiche dès l'ouverture, même avec des milliers de titres, et les ajouts apparaissent sans rescan.
- **Analyses de fond fiables** : Niveau sonore et empreintes calculés dans WorkManager, reprise après fermeture ou redémarrage, respect de la batterie (« Analyser seulement en charge »).
- **Recherche dans les Réglages** : Un champ en tête des Réglages, accents et mots-clés compris, ouverture directe de la bonne page.
- **Éditeur de Tags ID3** : Modifiez titre, artiste, album et pochette directement dans l'application.
- **Paroles Synchronisées (.LRC)** : Affichage automatique des paroles (fichiers `.lrc` locaux ou via l'API [LRCLIB](https://lrclib.net)).
- **Playlists Intelligentes & Export M3U8** : Créez, triez, dupliquez et exportez vos listes d'écoute facilement.
- **Webradios Intégrées** : Écoutez vos flux radio en direct directement depuis l'application.

---

## 📦 Deux distributions

Une seule base de code, deux « saveurs » Gradle (dimension `store`), même `applicationId` :

| | `github` (APK, distribution directe) | `play` (Google Play Store) |
|---|---|---|
| Mises à jour depuis les releases GitHub (`REQUEST_INSTALL_PACKAGES`) | oui | non (le Store s'en charge) |
| Téléchargement audio (yt-dlp) et Découpe | oui | non |
| Discord Rich Presence | oui (webhook aussi) | non (webhook seulement) |
| Alarme exacte des réveils | `USE_EXACT_ALARM` | `SCHEDULE_EXACT_ALARM`, à accorder dans les réglages Android, repli approximatif |
| Autorisation d'images (`READ_MEDIA_IMAGES`) | oui, facultative | non (sélecteur d'images du système) |

Les documents de publication (politique de confidentialité, sécurité des données, fiches, permissions, liste de publication) sont dans [`docs/play-store/`](docs/play-store/). Rien n'est publié sur le Play Store à ce jour.

---

## 📥 Installation & Téléchargement

### Méthode 1 : Téléchargement direct (Recommandé)
1. Rendez-vous sur la page des [**Dernières Versions (Releases)**](https://github.com/Gomze31/synxio-player/releases/latest).
2. Téléchargez l'APK de votre processeur : `synxio-player-vX.Y.Z-arm64-v8a.apk` pour presque tous les téléphones récents (~75 Mo), `-armeabi-v7a` pour les anciens téléphones 32 bits. Dans le doute, `synxio-player-vX.Y.Z.apk` fonctionne partout (~235 Mo). La mise à jour intégrée choisit seule le bon fichier.
3. Ouvrez le fichier sur votre appareil Android et autorisez l'installation depuis des sources inconnues si demandé.

> 💡 **Mises à jour automatiques** : Synxio intègre un vérificateur de mise à jour direct. Vous recevrez une notification dès qu'une nouvelle version est disponible sur GitHub !

---

### Montre (Wear OS)

Synxio pilote la lecture du téléphone depuis une montre Wear OS (testé sur Galaxy Watch 7) :
lecture/pause, précédent/suivant, cœur, volume à la couronne, lancement des favoris, de la
lecture aléatoire, de la reprise ou de « Surprends-moi », plus une tuile et une complication
« en cours ». La montre ne stocke aucune musique : c'est une télécommande.

**Installation** (l'APK montre n'est pas sur le Play Store) :

1. Sur la montre : *Paramètres → À propos de la montre → Logiciel*, sept appuis sur
   *Version du logiciel*. Puis *Options de développeur* : activer *Débogage ADB* et
   *Débogage via Wi-Fi*. La montre affiche son adresse IP.
2. Sur le PC, montre et PC sur le même Wi-Fi :
   ```powershell
   adb connect <ip-montre>:5555
   adb -s <ip-montre>:5555 install -r synxio-player-wear-vX.Y.Z.apk
   ```
   Accepter l'invite de débogage sur la montre.
3. Installer la même version de `synxio-player-vX.Y.Z.apk` sur le téléphone. Versions
   différentes : la montre demande une mise à jour.

Prérequis : services Google Play sur le téléphone et la montre (c'est déjà le cas si la
montre est appairée par Galaxy Wearable ou Wear OS).

## 🚀 Démarrage & Compilation

### Prérequis
- **JDK 17**
- **Android Studio Ladybug ou version plus récente**
- **Android SDK Platform 37.2** (Compatibilité de Android 9 `minSdk 28` à Android 17 `targetSdk 37`)
- **Gradle 9.8 / AGP 9.4** : le Kotlin est intégré à AGP, aucun plugin `kotlin-android` à ajouter

### Cloner et compiler en local

La variante GitHub nécessite les huit exécutables vérifiés avant Gradle. Le [guide FFmpeg](native/README.md) détaille les commandes Linux et la récupération des artefacts depuis Windows et macOS. Play fonctionne sans ces fichiers.

```bash
# 1. Cloner le dépôt
git clone https://github.com/Gomze31/synxio-player.git

# 2. Accéder au dossier du projet
cd synxio-player

# Préparer la variante GitHub depuis le workflow de référence, ou recompiler selon native/README.md
gh run download 49298115827 --repo Gomze31/synxio-player --pattern "ffmpeg-*" --dir build/native
node native/stage.cjs

# 3. Compiler l'APK de développement (saveur github, complète)
./gradlew assembleGithubDebug

# 4. Installer sur un appareil connecté (ADB USB / Wi-Fi)
./gradlew installGithubDebug

# Saveur Play Store : APK de développement
./gradlew assemblePlayDebug

# Saveur Play Store : bundle (AAB) non signé, pour vérification locale seulement
./gradlew bundlePlayRelease -Psynxio.unsigned=true

# Tests JVM des deux saveurs
./gradlew testGithubDebugUnitTest testPlayDebugUnitTest
```

Sans `keystore.properties`, un build *release* échoue explicitement ; `-Psynxio.unsigned=true` autorise un AAB non signé (impossible à publier). Le test de lancement instrumenté (`app/src/androidTest`) se lance avec `./gradlew connectedGithubDebugAndroidTest` sur un appareil autorisé en ADB.

---

## 🏗️ Architecture du Projet

Le projet suit les principes de **Clean Architecture** et **MVVM** recommandés par Google pour Android :

```
fr.synxio.player
├── core/
│   ├── prefs/        # DataStore : Paramètres et préférences persistés
│   └── util/         # Utilitaires (formatage, recherche floue, permissions)
├── data/
│   ├── db/           # Room Database : Playlists, favoris, historique, cache
│   ├── media/        # MediaStore Scanner et observateur temps réel
│   ├── model/        # Modèles de données (Song, Album, Artist, Lyrics, Radio)
│   ├── lastfm/       # Client API Last.fm pour le scrobbling
│   └── repo/         # Repositories (MusicRepository, TagEditor, LyricsRepository)
├── playback/
│   ├── PlaybackService     # MediaLibraryService Media3 gérant ExoPlayer
│   ├── PlayerConnection    # MediaController reliant l'UI au Service
│   ├── MediaLibraryTree    # Arborescence multimédia pour Android Auto
│   ├── EqualizerController # Effets audio et égalisation
│   └── SleepTimer          # Minuterie de sommeil programmable
├── store/            # StoreFeatures / StoreScreens : une version par saveur (src/github, src/play)
├── ui/
│   ├── theme/calm/   # Jetons Onde : couleurs, typographie, mouvement, accent, effets (Onde.kt)
│   ├── design/       # Composants partagés (lignes, cartes, puces, boutons, feuilles…)
│   ├── nav/          # Coquille de navigation (4 destinations, barre ou rail)
│   ├── components/   # Composants applicatifs (mini-lecteur, menu de titre…)
│   ├── screens/      # Écrans (Accueil, Bibliothèque, Recherche, Toi, Lecteur, Réglages…)
│   └── viewmodel/    # State Holders (AppViewModel, PlayerViewModel)
└── widget/           # Widgets d'écran d'accueil Glance
```

---

## 🔒 Vie Privée & Sécurité

- **Zéro compte, zéro pistage** : aucune mesure d'audience, aucun rapport de plantage, aucun identifiant publicitaire.
- **Zéro publicité**.
- **Connexion réseau minimale et désactivable** : paroles en ligne (LRCLIB) et informations de titres mal identifiés (MusicBrainz, Cover Art Archive) sont activées par défaut et se coupent dans les Réglages ; recherche Deezer dans l'éditeur de tags et webradios (annuaire radio-browser) à la demande ; scrobbling Last.fm et ListenBrainz et webhook Discord désactivés par défaut ; recherche de mises à jour GitHub dans la distribution GitHub seulement.
- Bibliothèque, historique et réglages restent sur l'appareil ; jetons et clés sont chiffrés par le Keystore Android.
- Détails : [politique de confidentialité](docs/play-store/PRIVACY_POLICY.md) et [permissions](docs/play-store/PERMISSIONS.md).

---

## 📄 Licence

Ce projet est sous licence open-source **MIT**. Consultez le fichier [LICENSE](LICENSE) pour plus de détails.

---

<div align="center">

Développé avec passion pour les amoureux de musique.  
⭐ **N'hésitez pas à laisser une étoile sur GitHub si le projet vous plaît !**

</div>
