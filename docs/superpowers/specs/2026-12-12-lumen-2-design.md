# Synxio 7.1 « Lumen 2 » — retour de l'identité Lumen, en mieux

Date : 2026-12-12. Branche : `lumen-2`, partie de `main` (7.0.0, a3184d4).

## Pourquoi

La 7.0 a remplacé Lumen par « Calme » (fond neutre, un accent, aucun effet). Après l'avoir vue, le propriétaire juge
Calme « moche » et demande : « remet le truc d'avant en l'améliorant ». Ses reproches d'origine à Lumen restent
valables et guident l'« en mieux » :

- trop chargé / trop d'effets ;
- navigation confuse ;
- pas assez cohérent ;
- identité qui ne lui ressemblait pas (le violet « Iris » des débuts ; Lumen braise → magenta est l'identité du logo).

Donc : **l'éclat de Lumen sur la structure de la 7.0.** La navigation à quatre destinations, les Réglages en pages, la
bibliothèque de composants `ui/design/`, les saveurs github/play et tout le fonctionnel de la 7.0 restent. Ce qui
change, c'est la peau.

Référence de l'ancien Lumen : tag `v6.1.0`, `docs/DESIGN_LUMEN.md`, `ui/theme/{Tokens,Type,Glass,Color,Theme}.kt`,
`ui/components/Lumen.kt`, `ui/components/MotionModifiers.kt` (lire avec `git show v6.1.0:<chemin>`).

## Les trois idées de Lumen, reprises

1. **Une scène.** Fond encre `#0C0A10` en sombre, papier chaud `#FAF6F1` en clair, noir pur en AMOLED. Une aurore
   (`Aurora`) dessine trois halos aux couleurs de la pochette en cours ; ils dérivent lentement pendant la lecture
   (un tour en 40 s), s'immobilisent en pause.
2. **Du verre posé sur la lumière.** `Modifier.glass()` : voile translucide, reflet en haut à gauche, liseré lumineux.
   Aucun flou en temps réel.
3. **Une signature.** Le dégradé braise → magenta du logo (`#FFB05C → #FF8A4C → #FF6A5E → #FF5873 → #FF4F8B`), ou
   dérivé de l'accent quand l'accent vient de la pochette. Réservé aux gestes importants : bouton lecture,
   progression, capsule de l'onglet actif, action principale d'un écran, ligne de paroles chantée.

## « En mieux » : les règles qui corrigent les reproches

- **Moins d'effets, mieux placés.** L'aurore n'existe que derrière l'en-tête de l'Accueil et derrière le lecteur
  (plein écran). Ailleurs, la scène est le fond encre/papier uni. Le verre est réservé aux surfaces flottantes :
  mini-lecteur, barre de navigation, feuilles, cartes de l'Accueil. Les listes restent des listes nettes.
- **Pas de skins, pas de presets, pas de shaders, pas de visualiseur, pas de canvas** : ils restent supprimés (source
  d'incohérence). Un seul lecteur, bien fait.
- **Cohérence** : tous les effets passent par les primitives de `ui/theme/` (`glass`, `Aurora`, `signatureBrush`,
  `glow`) et les composants de `ui/design/`. Aucun écran ne dessine son propre dégradé.
- **Réglage « Effets lumineux »** (Apparence), activé par défaut : coupé, plus d'aurore ni de lueur ; le verre devient
  une surface opaque légèrement teintée. « Réduire les animations » coupe toute animation infinie (aurore, défilement).
- **Lisibilité** : contraste vérifié par tests (texte ≥ 4,5:1 sur la scène et sur le verre), cibles ≥ 48 dp,
  aurore assez sombre/assez pâle pour ne jamais passer sous un texte qui deviendrait illisible (voile sur l'en-tête).

## Typographie

Bricolage Grotesque pour les titres (display, headline, title), Manrope pour le texte, chiffres tabulaires conservés.
Même mécanisme de polices téléchargeables Google Fonts que la 7.0 (repli `sans-serif`).

## Mouvement et signatures d'interaction

Reprises de Lumen, avec la discipline de la 7.0 (`CalmMotion` devient la source des durées) :

- lecture/pause : morph triangle → deux barres ;
- cœur : éclat de huit étincelles à l'ajout ;
- barre de navigation : capsule en dégradé signature qui glisse vers l'onglet actif ;
- mini-lecteur en verre teinté par la pochette ; balayer ← suivant, → précédent, ↑ ouvrir ;
- lecteur : halo de la couleur du morceau derrière la pochette ; changement de palette en 900 ms ;
- ressorts pour le spatial, courbes courtes pour les opacités.

Les transitions de navigation partagées entre écrans restent retirées (bogues de la 6.x) ; seule la pochette
mini-lecteur → lecteur est partagée, comme en 7.0.

## Couleurs

| Rôle | Sombre | Clair | AMOLED |
|---|---|---|---|
| scène (`background`) | `#0C0A10` | `#FAF6F1` | `#000000` |
| surface | `#16131C` | `#FFFFFF` | `#0B0A0E` |
| surface relevée | `#1E1A26` | `#FFFFFF` | `#141219` |
| encre | `#F4F1F8` | `#1B1720` | `#F4F1F8` |
| encre atténuée | `#B3ADBE` | `#625B6B` | `#B3ADBE` |
| liseré | `#2A2533` | `#E8E1D8` | `#211D28` |

Valeurs de départ : l'implémentation peut les ajuster pour tenir les contrastes, en le notant dans
`docs/DESIGN_LUMEN.md`. Accent par défaut : braise `#FF6A5E` en sombre ; une valeur assombrie en clair qui tient
4,5:1 avec du blanc. Les accents « pochette », Material You et les huit teintes de la 7.0 restent.

## Périmètre

Phase A (point de contrôle avec le propriétaire, captures avant/après) :
jetons, typographie, primitives (`glass`, `Aurora`, `signatureBrush`, `glow`), composants de `ui/design/`, coquille
(barre de navigation, mini-lecteur), Accueil, Lecteur, Bibliothèque ; captures de la vitrine régénérées.

Phase B : Recherche, Toi, Réglages, détails, feuilles et dialogues, Bienvenue, modes et outils, widgets (scène encre,
bouton lecture en dégradé), montre si son thème diverge ; réglage « Effets lumineux » ; `docs/DESIGN_LUMEN.md` (nouveau)
remplace `DESIGN_CALME.md` ; README, page publique et notes de version 7.1.0.

Hors périmètre : toute fonction d'écoute, la navigation, les saveurs, les données. Aucune migration de base.

## Tests

- Tests de jetons : contrastes encre/scène, encre/verre, texte sur accent et sur dégradé.
- `NoLumenImportsTest` (qui interdisait l'ancien Lumen) est remplacé par un test qui interdit les couleurs en dur et
  les dégradés hors `ui/theme/`.
- Les tests Compose existants (`ui/design`, écrans) restent verts ; captures de la vitrine régénérées
  (`-Psynxio.screenshots=true`) et relues à l'œil.

## Décisions prises pendant la phase A

- **Paquet `ui/theme/calm` conservé.** 103 fichiers l'importent ; le renommer n'apporte rien au rendu et grossit
  le diff. Les primitives Lumen vivent dans `ui/theme/calm/Lumen.kt`. Coût si faux : un renommage mécanique plus tard.
- **Braise claire `#D23F37`** (4,66:1 avec du blanc ; `#D9433A` n'atteignait que 4,36:1). Elle remplace le vermillon en
  tête des huit teintes fixes ; la braise sombre `#FF6A5E` (7:1 sur l'encre) en est la paire.
- **Rayons 8 / 14 / 22 dp** (au lieu de 6 / 10 / 16) : Lumen est plus rond. Boutons et puces en pilule.
- **Signature** : le dégradé du logo tant que l'accent est celui de Synxio ; avec un accent choisi (pochette,
  Material You, teinte fixe), un dégradé dérivé de cet accent, avec blanc ou encre selon le meilleur contraste.
- **Ligne de paroles chantée au dégradé en sombre seulement** : en clair, les arrêts clairs du dégradé tombent
  sous 3:1 sur le papier ; la ligne garde l'accent.
- **Verre sans flou** : un voile translucide, un reflet et un liseré, lisibles grâce à la scène. Effets coupés :
  surface opaque et liseré simple.
- **`NoLumenImportsTest` garde son nom** mais change de règle : l'ancien Lumen 6 (shaders, scènes, visualiseur,
  paquet `ui.theme` hors `calm`) reste interdit, et `Color(0x…)` comme `Brush.*Gradient` sont interdits hors
  `ui/theme/` et `widget/` (Glance ne voit pas le thème Compose).
- **Captures Robolectric en police système** : le fournisseur Google Fonts n'est pas joignable sous Robolectric ;
  sur un téléphone avec les services Play, Bricolage Grotesque et Manrope se chargent au premier lancement.
