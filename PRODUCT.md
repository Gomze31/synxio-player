# Product

<!-- impeccable:product-schema 1 -->

## Platform
android

## Users
D'abord son auteur : quelqu'un qui écoute sa propre musique (fichiers locaux) et des webradios sur son
téléphone Android, au quotidien, chez soi, dans les transports, en voiture (Android Auto), à la montre
(Wear OS). L'appli est publiée pour le public sur GitHub (APK), pour les gens qui veulent la même chose.

## Product Purpose
Lecteur de musique Android libre (licence MIT) pour ses fichiers et ses webradios : sans compte, sans
publicité, sans pistage. Réussite : une appli qu'on a envie d'ouvrir, qui joue sa propre bibliothèque mieux
qu'un service de streaming, et qui ne demande rien en échange.

## Positioning
Pas un clone de Spotify : la bibliothèque est la tienne (fichiers locaux), rien ne part sur un serveur, et
les fonctions d'écoute avancées (égaliseur, paroles synchronisées, Flow, mixes, statistiques d'écoute,
Android Auto, montre) sont gratuites et hors ligne.

## Operating Context
Usage d'une main sur téléphone, souvent en mouvement ; écran de verrouillage et notification média ;
Android Auto au volant ; Wear OS au poignet ; widgets d'écran d'accueil. Tablettes et paysage pris en
charge (rail de navigation à partir de 600 dp).

## Capabilities and Constraints
- Écrans : Accueil (reprendre, Flow, mixes quotidiens), Lecteur (pochette, progression, paroles, file),
  Bibliothèque (playlists, albums, artistes, titres, dossiers, genres, livres audio, radios), Recherche,
  Toi (statistiques, insights), Réglages en sept pages, Égaliseur, outils.
- Stack : Kotlin, Jetpack Compose, Media3, Room, Hilt, Glance (widgets) ; minSdk 28, targetSdk 37.
  Appareil de test : Android 17.
- Deux distributions : `github` (APK, mise à jour intégrée) et `play` (conforme au Play Store, non publiée
  pour l'instant).
- Français et anglais pour tout texte visible.
- Réglages « Réduire les animations » et « Effets lumineux » : tout effet doit pouvoir se couper.

## Brand Commitments
- Nom « Synxio Player », logo aux cinq barres en dégradé braise → magenta.
- Sans compte, sans publicité, sans pistage : jamais de promesse contraire dans l'interface.
- Le style visuel 7.x (Calme puis Lumen 2) est remplacé à la demande de l'utilisateur (déc. 2026) par un
  nouveau style complet. Direction donnée par l'utilisateur, contraignante : sombre et immersif,
  transparences et flous subtils (glassmorphism), Material 3 Expressive, couleurs dynamiques tirées de la
  pochette, animations fluides, typographie expressive, commandes accessibles, vraie intégration Android 17 ;
  « pas un simple clone de Spotify ».

## Evidence on Hand
- Captures générées par `ShowcaseScreenshotsTest` (`site/assets/screens/`), page publique `site/`.
- Pas de témoignages, de chiffres d'usage ni de presse : ne pas en inventer.

## Product Principles
1. La musique de l'utilisateur est le sujet : pochettes et titres avant le décor.
2. Rien ne sort de l'appareil sans action explicite.
3. Premium sans contrepartie : aucune fonction derrière un compte ou un paiement.
4. Tout effet est réglable : beau par défaut, sobre sur demande, jamais au détriment de la lecture.

## Accessibility & Inclusion
Cibles tactiles de 48 dp minimum, contrastes vérifiés par les tests (texte ≥ 4,5:1), réglage « Réduire les
animations » respecté partout, TalkBack (rôles et libellés sur les commandes).
