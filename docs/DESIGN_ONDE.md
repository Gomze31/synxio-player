# Onde — système de design de Synxio Player (8.0)

Onde remplace Lumen 2 (7.1). Direction : glassmorphism maîtrisé et Material 3 Expressive, sombre par
défaut, la pochette en cours comme matière première. Le contrat de direction complet est dans
[`docs/superpowers/specs/2026-12-13-onde-design.md`](superpowers/specs/2026-12-13-onde-design.md) ;
ce document décrit ce qui est livré et comment s'en servir.

Tout vit dans `app/src/main/java/fr/synxio/player/ui/theme/calm/` (nom de paquet historique, gardé
pour ne pas toucher 100 fichiers) et `ui/design/`.

## 1. Principes

1. **La pochette devient la pièce.** Lecteur, Accueil, albums et playlists reposent sur la pochette
   en cours, agrandie et floutée. L'interface se colore d'elle.
2. **Le verre ne sert qu'à ce qui flotte.** Barre de navigation, mini-lecteur : ils floutent le
   contenu qui défile dessous. Jamais de verre décoratif sur une carte posée.
3. **Une seule signature : l'Onde.** La progression ondule pendant la lecture et retombe à plat en
   pause (lecteur, mini-lecteur), et dessine l'arc de tempo du Flow du jour. Nulle part ailleurs.
4. **Contrôles Material standard.** Formes et mouvements expressifs, mais rôles, cibles (48 dp) et
   comportements de Material 3.
5. **Tout se coupe.** « Effets visuels » coupés : surfaces pleines. « Réduire les animations » :
   fondus brefs, onde à plat, pochette immobile.

## 2. Couleur

- `OndeScheme.of(seed, dark, amoled)` : schéma Material complet (MaterialKolor, style *Vibrant*)
  tiré d'une graine. Graine : la pochette en cours, Material You, ou une des huit teintes fixes ;
  sans rien, la braise Synxio `OndeSeed` (#FF6A5E).
- Changement de pochette : fondu de 700 ms (`CalmMotion.SCHEME_FADE`) entre les deux schémas
  (`lerpScheme`), coupé par « Réduire les animations ».
- `CalmColors` (API des écrans) est une vue du schéma (`ColorScheme.toCalm`) :

| CalmColors | Rôle Material |
|---|---|
| background | surface |
| surface | surfaceContainer |
| surfaceRaised | surfaceContainerHigh |
| surfaceSunken | surfaceContainerLowest |
| ink / inkMuted / inkFaint | onSurface / onSurfaceVariant / outline |
| hairline | outlineVariant |
| accent / onAccent | primary / onPrimary |
| danger | error |

- Tuiles nommées (genres) : `rememberNamedTone(name)` tire une teinte stable du nom et la passe
  dans le même moteur, pour un texte au contraste garanti.
- Contrastes vérifiés par `CalmThemeTest` : encre/scène ≥ 7:1, encre secondaire ≥ 4,5:1,
  accent/scène ≥ 3:1, texte sur accent ≥ 4,5:1, y compris pour des graines claires, sombres ou grises.

## 3. Typographie

Google Sans Flex (variable, OFL, embarquée dans `res/font`, licence et règles de marque dans
`assets/licenses`). Deux familles tirées du même fichier :

- **Affichage** : largeur 112, arrondi 100, taille optique 40 (titres d'écran, titres de section).
- **Texte** : largeur 100, arrondi 0, taille optique 14.

| Style | Taille / interligne (sp) | Graisse |
|---|---|---|
| display | 40/44 | ExtraBold |
| headline | 28/34 | Bold |
| title | 20/26 | SemiBold |
| body / bodyStrong | 16/24 | Normal / SemiBold |
| label | 14/20 | Medium |
| caption | 12/16 | Medium |
| lyrics | 28/36 | Bold |

## 4. Formes et espace

- Rayons `Radii` : xsmall 8, small 12, medium 20, large 28, xlarge 36 dp ; pilules à 50 %.
- Boutons : pilules qui se resserrent sous le doigt (50 % → 30 %, ressort).
- Bouton lecture : forme Material 3 Expressive qui passe du « cookie » à neuf lobes (à l'arrêt) au
  cercle (en lecture), `MorphShape(PlayMorph, progress)`.
- Espace `Space` : 4 / 8 / 12 / 16 / 24 / 32 / 48 dp, marge d'écran 20 dp (32 dp à partir de 600 dp).

## 5. Effets (`Onde.kt`)

| API | Usage |
|---|---|
| `Ambience(artwork, drifting, veilTop, veilBottom)` | Pochette agrandie, floutée (72 dp) et saturée, sur un champ de couleur du schéma, sous un voile de la scène. Lecteur, en-tête de l'Accueil, albums et playlists, bandeau Flow. Respire lentement en lecture. |
| `Modifier.glassSource()` / `Modifier.glass(shape, tint)` | Verre réel (Haze, Android 12+) : la coquille marque le contenu, la navigation et le mini-lecteur le floutent (28 dp, voile teinté, grain léger, liseré de lumière). Avant Android 12 ou effets coupés : surface tonale opaque. |
| `Modifier.lightEdge(shape)` | Liseré de 1 dp, vif en haut, éteint en bas. Feuilles, bandeau Flow. |
| `rememberWaveMotion(playing)` + `DrawScope.drawWave(...)` | L'Onde : amplitude sur ressort (0 en pause), phase qui défile. Lue au dessin, ne recompose rien. |
| `Modifier.fadeEdges(top, bottom)` | Bords fondus des listes qui défilent sous des commandes (paroles, file). |

## 6. Composants clés (`ui/design`)

- `RowGroup { … }` : carte tonale (28 dp, retrait 12 dp) qui rassemble les lignes d'une section ;
  les lignes posées dedans prennent la marge de la carte (`LocalRowInset`). Réglages, « Toi »,
  recherches récentes.
- `NavRow` : pastille d'icône tonale (`IconBadge`, 40 dp), titre, sous-titre, chevron.
- `ProgressSlider(playing)` : part écoulée en onde, reste plat tonal, pouce en barre de 4 × 28 dp.
- `WaveLine` : onde fine du mini-lecteur.
- `PlayButton`, `TonalIconAction` (précédent/suivant en pilules tonales), `PrimaryButton` (plein),
  `SecondaryButton` (tonal).

## 7. Écrans

- **Lecteur** : environnement de pochette, pochette qui recule d'un pas en pause, onde de
  progression, groupe de transport expressif, paroles à la couleur primaire avec bords fondus.
- **Accueil** : environnement en tête, carte « Reprendre » en verre, bandeau Flow du jour (arc de
  tempo en onde), étagères.
- **Albums, artistes, playlists** : environnement en tête, pochette sur ombre neutre.
- **Recherche** : récentes groupées, genres en tuiles de couleur.
- **Égaliseur** : courbe lissée des bandes, réglable au glisser ; curseurs conservés pour
  l'accessibilité.
- **Réglages, « Toi »** : sections en cartes groupées.
- **Widgets** : bouton lecture en disque plein (accent de la pochette ou braise), aucun dégradé.

## 8. Interdits

Texte en dégradé, ombres ou halos colorés, verre décoratif, sur-titres en capitales espacées,
couleurs codées en dur hors `ui/theme` (vérifié par `NoLumenImportsTest`), retour des API de
Lumen 2 (`Aurora`, `LumenSignature`, `glow`, `halo`, `Sparks`).

## 9. Vérifier

```powershell
.\gradlew.bat :app:testGithubDebugUnitTest --tests "fr.synxio.player.showcase.*" "-Psynxio.screenshots=true"
```

Écrit les captures de la page publique (`site/assets/screens`) et une galerie d'audit de dix écrans
de plus dans `app/build/design-audit`.
