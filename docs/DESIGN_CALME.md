# Synxio « Calme » — système de design (v7)

Calme tient en trois règles :

1. **La pochette est la seule image forte.** L'interface est neutre et typographique : pas d'aurore, pas de
   verre, pas de dégradé, pas de halo, pas de lueur. L'élévation se lit par le ton de la surface, jamais par
   une ombre portée.
2. **Un seul accent, utilisé avec parcimonie.** Il marque uniquement : le bouton lecture, la progression,
   l'onglet actif, l'action principale d'un écran, la ligne de paroles chantée. Tout le reste est en encre ou
   encre atténuée.
3. **Un seul système partout.** Chaque écran est construit avec les composants de `ui/design/`. Aucun écran ne
   dessine ses propres boutons ni ses propres couleurs.

## Où vivent les choses

| Fichier | Contenu |
|---|---|
| `ui/theme/calm/CalmColors.kt` | `CalmColors` (rôles), `CalmPalettes` (`Light`, `Dark`, `Black`, `FixedAccents`), `CalmThemeMode`, `AccentSource` |
| `ui/theme/calm/CalmTokens.kt` | `Space` (grille de 4 dp, marges d'écran, cible tactile), `Radii` |
| `ui/theme/calm/CalmType.kt` | `InstrumentSans`, `CalmTypography`, chiffres tabulaires (`tabular()`) |
| `ui/theme/calm/CalmMotion.kt` | durées, courbes, `effective`, `fade`, `spatial` |
| `ui/theme/calm/AccentResolver.kt` | fonctions pures : `resolve` (accent à contraste garanti), `onAccent`, `contrast` |
| `ui/theme/calm/CalmTheme.kt`, `SynxioCalmTheme.kt` | fournisseur du thème (`CalmTheme.colors`, `.type`, `.reduceMotion`) et branchement sur les réglages |
| `ui/theme/calm/ArtworkColors.kt` | teinte dominante de la pochette (graine d'accent) |
| `ui/design/` | composants partagés (voir plus bas) |
| `ui/nav/AppShell.kt` | coquille : contenu, mini-lecteur, barre de navigation (< 600 dp) ou rail (≥ 600 dp), lecteur |

Se référer toujours à `CalmTheme.colors`, `CalmTheme.type`, `Space`, `Radii` : jamais de `Color(0x…)`, de `dp` de
mise en page ou de `sp` en dur dans un écran.

## Couleurs

Rôles : `background`, `surface` (cartes, listes), `surfaceRaised` (feuilles, mini-lecteur), `surfaceSunken`
(champs, pistes), `ink` (texte principal), `inkMuted` (secondaire), `inkFaint` (désactivé, aide), `hairline`
(séparateurs), `danger`, `accent`, `onAccent`.

| Rôle | Clair | Sombre | Noir (AMOLED) |
|---|---|---|---|
| `background` | `#F6F5F2` | `#121212` | `#000000` |
| `surface` | `#FFFFFF` | `#1B1B1B` | `#0E0E0E` |
| `surfaceRaised` | `#FFFFFF` | `#232323` | `#161616` |
| `surfaceSunken` | `#ECEAE5` | `#0C0C0C` | `#000000` |
| `ink` | `#1A1918` | `#F2F1EE` | `#F2F1EE` |
| `inkMuted` | `#66635D` | `#A19E97` | `#A19E97` |
| `inkFaint` | `#9C988F` | `#6E6B65` | `#6E6B65` |
| `hairline` | `#E2DFD8` | `#2C2C2C` | `#222222` |
| `danger` | `#C2341B` | `#FF7A66` | `#FF7A66` |

**Accent.** Trois sources (Réglages › Apparence › Couleur d'accent, `AccentSource`) :

- *Pochette* (défaut) : teinte dominante de la pochette, ramenée par `AccentResolver.resolve` à un contraste
  ≥ 3:1 sur `background` (éléments d'interface, `MIN_UI_CONTRAST`).
- *Material You* (Android 12+) : couleur principale du système, même correction.
- *Fixe* : huit teintes (`CalmPalettes.FixedAccents`, paires clair / sombre, chacune ≥ 3:1 sur les trois fonds).

**Vermillon Synxio** : accent par défaut, `#D54326` en clair (la valeur de la spec, `#D9482B`, échouait à 4,5:1
avec du blanc dessus ; elle a été assombrie) et `#FF7452` en sombre et noir.

**`onAccent`** (texte ou icône posé sur l'accent) : blanc ou `ink`, selon le meilleur contraste, si celui-ci est
≥ 4,5:1 (`MIN_TEXT_CONTRAST`) ; **sinon noir** (repli). Le contraste prime sur l'identité : sur une pochette dont la
teinte est très claire, le texte de l'accent est noir.

Transition d'accent au changement de piste : fondu de couleur de 400 ms (`CalmMotion.ACCENT_FADE`), coupé si les
animations sont réduites.

**Fond du lecteur** : aplat de la couleur de pochette mélangée à 12 % (clair) / 18 % (sombre) dans `background`
(`PlayerState.kt`). Pas de flou. Réglable (« Fond teinté par la pochette »).

## Typographie

Une seule famille, **Instrument Sans**, via le fournisseur Google Fonts (repli : `sans-serif` du système).
Chiffres tabulaires pour durées, compteurs et BPM.

| Style | Taille / interligne | Graisse | Usage |
|---|---|---|---|
| `display` | 34 / 40, −0,5 | SemiBold | titre de destination |
| `headline` | 24 / 30, −0,3 | SemiBold | titre du lecteur, en-tête de détail |
| `title` | 18 / 24 | SemiBold | titres de section |
| `body` | 16 / 22 | Regular | texte, titre d'une ligne |
| `bodyStrong` | 16 / 22 | Medium | titre de ligne active |
| `label` | 14 / 20 | Medium | boutons, puces, onglets |
| `caption` | 13 / 18 | Regular | sous-titre de ligne, métadonnées |
| `overline` | 12 / 16, +0,6 | Medium | sur-titres rares |
| `lyrics` | 26 / 34 | SemiBold | paroles |

## Espaces, formes, cibles

- Grille de 4 dp : `xs 4`, `s 8`, `m 12`, `l 16`, `xl 24`, `xxl 32`, `xxxl 48`.
- Marge d'écran : 20 dp (`Space.screen`), 32 dp à partir de 600 dp (`Space.screenWide`, `Space.screenFor`).
- Rayons : `small 6` (puces, petites pochettes), `medium 10` (cartes, pochettes de grille), `large 16` (feuilles,
  grande pochette du lecteur). Bouton lecture : cercle.
- **Cibles tactiles ≥ 48 dp** (`Space.touchTarget`), partout, y compris sur les icônes seules.
- Icônes : `Icons.Rounded`, 24 dp, en `ink` ou `inkMuted`.

## Mouvement

Fonctionnel uniquement : rien ne bouge sans action de l'utilisateur ou changement d'état.

- Durées : `QUICK` 120 ms (pression, état), `STANDARD` 220 ms (apparition, onglet), `EMPHASIS` 320 ms
  (ouverture du lecteur). Sortie = 70 % de l'entrée (`CalmMotion.exit`).
- Courbes : `FastOutSlowIn` pour l'espace, linéaire pour l'opacité.
- Conservé : morph lecture/pause, pochette partagée mini-lecteur → lecteur, balayage du mini-lecteur,
  glisser-déposer de la file, retour prédictif.
- Retiré : aurore, vinyle, reflets, étincelles, cascades d'apparition, pochettes feuilletées, projecteur,
  rebonds.
- **`reduceMotion`** : activé par le réglage « Réduire les animations » *ou* par l'animation système désactivée
  (`SynxioCalmTheme`). Toute animation passe par `CalmMotion.fade` / `spatial` / `effective`, qui plafonnent la
  durée à 120 ms ; l'accent n'est plus animé.

## Composants (`ui/design/`)

Un fichier par famille, API sans état. Les noms réels du code :

| Famille | Composants |
|---|---|
| `Headers.kt` | `DestinationHeader`, `DetailHeader`, `CalmTopBar`, `SectionHeader` |
| `Rows.kt` | `TrackRow`, `MenuRow`, `NavRow` |
| `Cards.kt` | `MediaCard`, `MediaTile` |
| `Chips.kt` | `CalmChip`, `ChipRow` |
| `Buttons.kt` | `PrimaryButton`, `SecondaryButton`, `DangerButton`, `CalmTextButton`, `IconAction`, `PlayButton` |
| `SettingRows.kt` | `SettingRow`, `SwitchRow`, `SliderRow`, `ChoiceRow` |
| `Sheets.kt`, `Dialogs.kt` | `CalmSheet`, `OptionsSheet`, `ConfirmSheet`, `NameSheet`, `SheetButtons` |
| `States.kt` | `EmptyState`, `ErrorState`, `LoadingList` (squelettes statiques) |
| `Progress.kt` | `ProgressSlider` |
| `SearchField.kt`, `Snackbar.kt` | `SearchField`, `CalmTextField`, `CalmSnackbar` |
| `Artwork.kt` | `Artwork`, `ArtworkMosaic` |

Le mini-lecteur est `ui/components/MiniPlayer.kt` ; la coquille de navigation `ui/nav/AppShell.kt`.

Règles d'usage : un seul `PrimaryButton` par écran ; sélection d'une puce = fond `ink`, texte `background` ;
l'accent est réservé aux emplois listés en tête de ce document.

## Règles de contribution

- **Pas de dégradé, de halo, de lueur, de verre, de flou ni d'ombre portée** pour décorer (revue de code).
  `NoLumenImportsTest` lit les sources et échoue si un écran importe de nouveau l'ancien système Lumen.
- **Chaînes FR + EN** : toute chaîne visible est une ressource, dans `values/` (français) **et** `values-en/`
  (anglais).
- **Accessibilité** : cibles ≥ 48 dp, contraste vérifié par les tests de jetons et d'`AccentResolver`, curseurs et
  icônes seules avec description, `reduceMotion` respecté.
- **Écrans** : `XxxRoute` (ViewModel, état) → `XxxScreen(state, actions)` sans état, testable sans Hilt.
- **Tests** : chaque composant de `ui/design/` a un test Compose (Robolectric) dans `app/src/test`.

## Historique

Remplace le système « Lumen » (v5 : aurore, verre, dégradé braise → magenta), supprimé en 7.0 ; ses types ne
subsistent que dans les migrations de préférences (`AppearanceMigration`), qui ignorent les anciens skins et
presets.
