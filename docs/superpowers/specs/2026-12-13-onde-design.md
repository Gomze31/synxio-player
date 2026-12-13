# Synxio 8 — « Onde » : spécification du nouveau style

Date : 2026-12-13. Remplace Lumen 2 (7.1). Demande de l'utilisateur : « je veux que tu fasse l'appli la plus
design possible », puis, à la question de direction, « Nouveau style complet » avec ce brief (résumé fidèle) :
lecteur Android 17 vraiment premium, moderne, fluide, immersif, identité forte, « pas un simple clone de
Spotify » ; glassmorphism + Material 3 Expressive ; interface sombre avec transparences et flous subtils ;
couleurs dynamiques adaptées à la pochette ; animations fluides et transitions soignées ; typographie expressive
et commandes accessibles ; écrans : Accueil, Lecture, Bibliothèque, Recherche, Égaliseur, Paramètres. Tous les
écrans comptent.

Produit : `PRODUCT.md`. Mode : Operate (application) — Material 3 gouverne structure, navigation et
commandes ; l'identité passe par la couleur, la typographie, la forme, la matière et un geste signature.

## Direction contract

- **Scène.** Le soir, dans les transports, au lit, au volant : une main, lumière basse. D'où le sombre par
  défaut et l'immersion. Le thème clair reste (réglage existant), traité en verre dépoli clair, jamais en
  inversion rapide ; le noir AMOLED reste.
- **La pochette devient la pièce.** Derrière l'Accueil et le Lecteur, la pochette en cours, agrandie et
  floutée (flou réel sur Android 12+, `RenderEffect`), saturée, assombrie par un voile de la couleur de
  surface : c'est l'environnement de l'appli. Sans pochette : un champ de couleur issu de la graine Synxio.
- **Couleur : stratégie « Committed », dynamique.** Toute la palette Material 3 (primary, containers,
  surfaces tonales) est générée depuis la couleur de la pochette (MaterialKolor, style Expressive) et fondue
  en 900 ms au changement de titre. Sources d'accent existantes conservées : pochette, Material You (fond
  d'écran), teinte fixe. Graine par défaut : braise Synxio `#FF6A5E`.
- **Verre.** Barre de navigation, mini-lecteur, feuilles, barres supérieures qui défilent : vrai flou
  d'arrière-plan (Haze, Android 12+), teinte de la surface du thème, liseré clair d'un pixel. Sous
  Android 12 ou avec « Effets visuels » coupé : surface opaque tonale. Le verre n'est jamais décoratif : il
  n'existe que sur ce qui flotte au-dessus du contenu.
- **Typographie.** Google Sans Flex (police variable OFL de Material 3 Expressive, embarquée), une seule
  famille. Titres d'affichage larges et arrondis (axes `wdth` et `ROND`), texte courant droit. Échelle
  Material : display, headline, title, body, label.
- **Forme.** Échelle Material 3 Expressive : 8 / 12 / 20 / 28 / 36 dp et pilule. Pochettes en 28 dp,
  cartes 20 dp. Le bouton lecture utilise les formes Material (`MaterialShapes`) : « cookie » à l'arrêt,
  cercle en lecture, avec morphing.
- **Mouvement.** Schéma de mouvement Expressive : ressorts spatiaux (légers rebonds) pour ce qui se déplace,
  ressorts sans rebond pour couleur et opacité. « Réduire les animations » : coupures nettes ou fondus brefs,
  onde à plat, pas de morphing.
- **Geste signature : l'Onde.** La progression de lecture est une onde sinusoïdale dessinée dans la couleur
  primaire, dont l'amplitude monte en lecture et retombe à plat en pause (ressort). On la retrouve dans le
  lecteur (grande) et le mini-lecteur (fine). Rien d'autre n'ondule.
- **Commandes.** Composants Material 3 standard, thémés : boutons pleins / tonaux / contour, groupe de
  boutons Expressive pour précédent / lecture / suivant, puces, interrupteurs, feuilles, barre et rail de
  navigation Material avec indicateur en pilule. Cibles 48 dp minimum. Retour prédictif respecté.

## Ce qui reste

Fonctions, textes, navigation à quatre destinations, Réglages en sept pages, tests de contraste, réglages
« Réduire les animations » et « Effets lumineux » (renommé « Effets visuels », même clé `glow_effects`).

## Ce qui part

Aurore à halos radiaux, dégradé signature braise → magenta sur les commandes (il reste dans le logo),
étincelles, lueurs colorées, Bricolage Grotesque et Manrope.

## Phases

- **A** — fondations (dépendances, police, palette dynamique, formes, mouvement, primitives Onde :
  environnement, verre, onde, bouton morphing), coquille (navigation, mini-lecteur), Lecteur, Accueil.
  Point d'étape avec captures.
- **B** — Bibliothèque, Recherche, Toi, Réglages, Égaliseur, feuilles et dialogues, bienvenue, widgets,
  doc `docs/DESIGN_ONDE.md`, README, page publique, notes 8.0.0.
