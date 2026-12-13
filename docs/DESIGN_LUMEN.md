# Synxio « Lumen 2 » — système de design (v7.1)

Lumen 2 reprend la lumière de Lumen (5.x–6.x) sur la structure de la 7.0 : la même navigation, les mêmes écrans, mais
une scène encre ou papier qui s'éclaire aux couleurs de la musique. Il tient en quatre règles :

1. **La lumière vient de la musique.** L'aurore prend les couleurs de la pochette en cours ; elle n'éclaire que deux
   endroits : le haut de l'Accueil et le lecteur. Les listes (Bibliothèque, détails, réglages) restent sur la scène
   unie, pour rester lisibles.
2. **Le verre flotte, le reste est posé.** Le verre (voile translucide, reflet, liseré) est réservé à ce qui flotte
   au-dessus du contenu : barre de navigation, mini-lecteur, carte « Reprendre ». Les feuilles sont opaques (le
   texte y reste net au-dessus du voile) mais portent le même liseré de lumière.
3. **Le dégradé signature marque les gestes importants.** Braise → magenta (les cinq barres du logo) : bouton
   lecture, progression, onglet actif, action principale d'un écran, poignée des feuilles, ligne de paroles chantée
   (en sombre). Nulle part ailleurs.
4. **Un seul endroit dessine la lumière.** Toute couleur et tout dégradé viennent de `ui/theme/calm/` ; les écrans
   assemblent les composants de `ui/design/`.

« **Effets lumineux** » (Réglages › Apparence › Mouvement, activé par défaut) coupe aurore, halos, lueurs et
étincelles et rend le verre opaque. « **Réduire les animations** » fige l'aurore et coupe les étincelles.

## Où vivent les choses

Le paquet garde le nom `calm` de la 7.0 (plus de 100 fichiers l'importent ; seul le rendu a changé).

| Fichier | Contenu |
|---|---|
| `ui/theme/calm/Lumen.kt` | `glass()`, `lightEdge()`, `glow()`, `halo()`, `Aurora`, `Sparks`, `LumenSignature`, `LocalGlowEffects`, `Lumen.signature` / `.glowEffects` / `.textBrush` |
| `ui/theme/calm/CalmColors.kt` | `CalmColors` (rôles), `CalmPalettes` (`Light`, `Dark`, `Black`, `EmberLight`, `EmberDark`, `FixedAccents`), `CalmThemeMode`, `AccentSource` |
| `ui/theme/calm/CalmTokens.kt` | `Space` (grille de 4 dp, marges d'écran, cible tactile), `Radii` |
| `ui/theme/calm/CalmType.kt` | `BricolageGrotesque`, `Manrope`, `CalmTypography`, chiffres tabulaires (`tabular()`) |
| `ui/theme/calm/CalmMotion.kt` | durées, courbes, `effective`, `fade`, `spatial` |
| `ui/theme/calm/AccentResolver.kt` | fonctions pures : `resolve` (accent à contraste garanti), `onAccent`, `contrast` |
| `ui/theme/calm/CalmTheme.kt`, `SynxioCalmTheme.kt` | fournisseur du thème (`CalmTheme.colors`, `.type`, `.reduceMotion`, signature, effets) et branchement sur les réglages |
| `ui/theme/calm/ArtworkColors.kt` | couleurs de la pochette (`seed`, `dominant`) : accent et aurore |
| `ui/design/` | composants partagés (voir plus bas) |
| `ui/nav/AppShell.kt` | coquille : contenu, mini-lecteur, barre de navigation en verre (< 600 dp) ou rail (≥ 600 dp) |

Jamais de `Color(0x…)` ni de `Brush.*Gradient` hors de `ui/theme/` : `NoLumenImportsTest` le vérifie (seuls les
widgets Glance, qui ne voient pas le thème Compose, ont leur propre table dans `widget/WidgetStyle.kt`).

## Couleurs

Rôles : `background` (la scène), `surface` (cartes, listes), `surfaceRaised` (feuilles, base du verre),
`surfaceSunken` (champs, pistes), `ink`, `inkMuted`, `inkFaint`, `hairline`, `danger`, `accent`, `onAccent`.

| Rôle | Clair | Sombre | Noir (AMOLED) |
|---|---|---|---|
| `background` | `#FAF6F1` (papier) | `#0C0A10` (encre) | `#000000` |
| `surface` | `#FFFFFF` | `#16131C` | `#0B0A0E` |
| `surfaceRaised` | `#FFFFFF` | `#1E1A26` | `#141219` |
| `surfaceSunken` | `#F0E9E1` | `#08070B` | `#000000` |
| `ink` | `#1B1720` | `#F4F1F8` | `#F4F1F8` |
| `inkMuted` | `#625B6B` | `#B3ADBE` | `#B3ADBE` |
| `inkFaint` | `#9A929F` | `#7A7385` | `#7A7385` |
| `hairline` | `#E8E1D8` | `#2A2533` | `#211D28` |
| `danger` | `#C2341B` | `#FF7A66` | `#FF7A66` |

**Accent par défaut : la braise Synxio**, `#FF6A5E` en sombre et noir (la barre centrale du logo, 7:1 sur l'encre),
`#D23F37` en clair (assombrie pour porter du blanc à 4,66:1). Les autres sources restent : *Pochette* (défaut),
*Material You*, *Fixe* (huit teintes, la braise en tête), toutes ramenées par `AccentResolver.resolve` à ≥ 3:1 sur
la scène. `onAccent` : blanc ou encre selon le meilleur contraste ≥ 4,5:1, sinon noir.

**Signature** (`LumenSignature`) : avec l'accent Synxio, le dégradé du logo
`#FFB05C → #FF8A4C → #FF6A5E → #FF5873 → #FF4F8B`, icône encre `#15111A` dessus (≥ 4,5:1 sur chaque arrêt). Avec un
autre accent, un dégradé dérivé de lui (plus chaud d'un côté, plus rosé de l'autre) et blanc ou encre, celui dont le
plus mauvais contraste est le meilleur.

**Texte au dégradé** (`Lumen.textBrush`) : seulement en sombre, effets allumés ; en clair les arrêts clairs
tombent sous 3:1 sur le papier, le texte garde l'accent.

## Les effets

| Effet | Où | Comportement |
|---|---|---|
| `Aurora` | Lecteur (plein écran), Accueil (en-tête, voile vers la scène), Bienvenue | Trois halos (graine de la pochette, teinte dominante, graine rosée) ; couleurs en fondu de 900 ms au changement de piste ; un tour d'orbite en 40 s pendant la lecture, figé en pause. Effets coupés : la scène, à peine teintée. |
| `glass()` | Barre de navigation, mini-lecteur (teinté par la pochette), carte « Reprendre » | Voile vertical translucide, reflet spéculaire en haut à gauche, liseré lumineux. **Pas de flou.** Effets coupés : surface opaque, filet. |
| `lightEdge()` | Feuilles | Le liseré du verre seul, sur une surface opaque. |
| `glow()` | Bouton lecture, capsule de navigation, pochette du lecteur | Ombre portée colorée. **Jamais sous du verre** : elle se verrait à travers. |
| `halo()` | Derrière la pochette du lecteur, derrière le logo du splash | Tache de lumière radiale qui déborde l'élément. |
| `Sparks` | Cœur du lecteur | Six points aux couleurs de la signature quand on ajoute un favori (520 ms). |

## Typographie

Deux polices variables embarquées dans `res/font` (licence OFL, texte dans `assets/licenses`), une instance par graisse via l'axe `wght` ; même rendu avec ou sans services Google Play :
**Bricolage Grotesque** pour les titres et les paroles, **Manrope** pour le texte. Chiffres tabulaires pour durées,
compteurs et BPM.

| Style | Famille | Taille / interligne | Graisse | Usage |
|---|---|---|---|---|
| `display` | Bricolage | 36 / 40, −0,8 | Bold | titre de destination |
| `headline` | Bricolage | 26 / 30, −0,4 | Bold | titre du lecteur, en-tête de détail |
| `title` | Bricolage | 19 / 24, −0,1 | SemiBold | titres de section |
| `body` | Manrope | 16 / 22 | Regular | texte, titre d'une ligne |
| `bodyStrong` | Manrope | 16 / 22 | SemiBold | titre de ligne active |
| `label` | Manrope | 14 / 20 | SemiBold | boutons, puces, onglets |
| `caption` | Manrope | 13 / 18 | Medium | sous-titre de ligne, métadonnées |
| `overline` | Manrope | 12 / 16, +1,2 | Bold | sur-titres |
| `lyrics` | Bricolage | 27 / 34, −0,3 | Bold | paroles |

## Espaces, formes, cibles

- Grille de 4 dp : `xs 4`, `s 8`, `m 12`, `l 16`, `xl 24`, `xxl 32`, `xxxl 48`.
- Marge d'écran : 20 dp (`Space.screen`), 32 dp à partir de 600 dp.
- Rayons : `small 8`, `medium 14` (cartes, pochettes de grille, mini-pochettes), `large 22` (feuilles, verre,
  grande pochette). Boutons et puces : pilule. Bouton lecture : cercle.
- **Cibles tactiles ≥ 48 dp** (`Space.touchTarget`), partout.
- Icônes : `Icons.Rounded`, 24 dp.

## Mouvement

- Durées : `QUICK` 120 ms, `STANDARD` 220 ms, `EMPHASIS` 320 ms ; sortie = 70 % de l'entrée.
- Signatures : morph lecture/pause, capsule de navigation qui glisse (ressort), étincelles du cœur, aurore qui
  dérive, pochette partagée mini-lecteur → lecteur, balayages du mini-lecteur, retour prédictif.
- Toujours retirés depuis la 7.0 : shaders, visualiseur, vinyle, skins du lecteur, presets, cascades d'apparition.
- **`reduceMotion`** (réglage *ou* animations système coupées) : durées plafonnées à 120 ms, aurore figée, pas
  d'étincelles, capsule qui saute.

## Composants (`ui/design/`)

| Famille | Composants |
|---|---|
| `Headers.kt` | `DestinationHeader`, `DetailHeader`, `CalmTopBar`, `SectionHeader` |
| `Rows.kt` | `TrackRow`, `MenuRow`, `NavRow` |
| `Cards.kt` | `MediaCard`, `MediaTile` |
| `Chips.kt` | `CalmChip` (pilule ; sélection : voile et liseré d'accent), `ChipRow` |
| `Buttons.kt` | `PrimaryButton` (dégradé signature), `SecondaryButton`, `DangerButton`, `CalmTextButton`, `IconAction`, `PlayButton` (dégradé, lueur) |
| `SettingRows.kt` | `SettingRow`, `SwitchRow`, `SliderRow`, `ChoiceRow` |
| `Sheets.kt`, `Dialogs.kt` | `CalmSheet` (liseré, poignée au dégradé), `OptionsSheet`, `ConfirmSheet`, `NameSheet`, `SheetButtons` |
| `States.kt` | `EmptyState`, `ErrorState`, `LoadingList` |
| `Progress.kt` | `ProgressSlider` (part écoulée au dégradé, pouce lumineux) |
| `SearchField.kt`, `Snackbar.kt` | `SearchField` (liseré au dégradé au focus), `CalmTextField`, `CalmSnackbar` |
| `Artwork.kt` | `Artwork`, `ArtworkMosaic` |

Widgets : scène encre ou papier, bouton lecture au dégradé du logo quand aucun accent de pochette n'est imposé
(`widget_play_signature.xml`), aucun autre effet.

## Règles de contribution

- **Effets** : uniquement par `Lumen.kt`, aux endroits listés plus haut. Une nouvelle surface flottante prend
  `glass()` ; une liste ne prend ni aurore ni verre.
- **Chaînes FR + EN** : toute chaîne visible dans `values/` **et** `values-en/`.
- **Accessibilité** : cibles ≥ 48 dp ; contrastes vérifiés par `CalmContrastTest`, `AccentResolverTest`,
  `LumenSignatureTest` ; `reduceMotion` et « Effets lumineux » respectés.
- **Écrans** : `XxxRoute` (ViewModel, état) → `XxxScreen(state, actions)` sans état, testable sans Hilt.
- **Captures** de la page publique : `.\gradlew.bat :app:testGithubDebugUnitTest --tests "fr.synxio.player.showcase.*" "-Psynxio.screenshots=true"`.

## Historique

- 5.x–6.x : **Lumen** (aurore, verre, shaders, skins). Jugé trop chargé.
- 7.0 : **Calme** (aplats, aucun effet). Jugé terne.
- 7.1 : **Lumen 2**, ce document. La spec et les décisions : `docs/superpowers/specs/2026-12-12-lumen-2-design.md`.
