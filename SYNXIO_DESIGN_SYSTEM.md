# Synxio Design System — Fluid Experience

Fluid Experience distingue trois choses dès le premier regard. Le fond situe l’utilisateur, la pochette identifie le morceau et la couleur active indique ce qu’il peut faire. Les surfaces sont calmes quand la musique s’arrête. Le mouvement correspond à la navigation, à la lecture ou à une manipulation.

## Grammaire visuelle

Les deux angles opposés d’une commande rappellent le pli du S. Le bouton de lecture se referme en cercle lorsque le morceau démarre. Le titre d’une section porte un trait court. Les grandes images restent nettes, avec un liseré fin sur la pochette active. Le dégradé indigo, violet et cyan marque les changements de plan et les niveaux audio. Le texte reste sur un fond uniforme ou sous un voile.

Le pictogramme associe les deux rubans et un triangle. Conserver les espaces entre les trois formes pour les petites tailles et le masque monochrome. Les sources sont `app/src/main/res/drawable/ic_launcher_foreground.xml`, le même chemin sous `wear`, `ic_stat_music.xml` pour la notification et `site/assets/logo.svg`. Le masque Android gère les coins du lanceur. Le SVG inclut son fond. La version monochrome repose sur la silhouette.

## Contrat de mise en œuvre

Le code Android se trouve sous `app/src/main/java/fr/synxio/player/ui`. Garder les noms historiques Calm et Onde permet aux écrans existants de partager ce système sans seconde hiérarchie de thèmes.

| Besoin | Point d’entrée | Règle |
| --- | --- | --- |
| Thème de l’application | `theme/calm/SynxioCalmTheme.kt` | Appliquer une fois au-dessus du graphe de navigation. Respecter le système et le facteur de police. |
| Couleurs de marque, formes, profondeur | `theme/calm/Fluid.kt` | Réserver les couleurs brutes et les pinceaux au thème. |
| Rôles lisibles par les composants | `CalmTheme.colors` et `MaterialTheme.colorScheme` | Lire les paires accent et encre sur accent ensemble. |
| Typographie | `CalmType.kt` | Utiliser un style nommé. Activer les chiffres tabulaires pour les temps. |
| Dimensions | `CalmTokens.kt` | Utiliser Space et Radii. |
| Mouvement | `CalmMotion.kt`, `Fluid.Motion`, `AppNavHost.kt` | Choisir le mouvement selon l’intention. |
| Verre et image ambiante | `Onde.kt` | Une source de flou pour les surfaces superposées, sans boucle de capture. |
| État de lecture | `PlayerRoute.kt`, `PlayerScreen.kt`, `FluidSpectrum.kt` | La fréquence audio ne doit pas devenir celle de recomposition de la route. |
| Composants communs | `ui/design` | Construire les pages à partir des composants avant d’ajouter une variante. |

### Palette

| Usage | Clair | Sombre | AMOLED |
| --- | --- | --- | --- |
| Scène | #F6F6FE | #101118 | #000000 |
| Carte | #FFFFFF | #191A2D | #0B0A0E |
| Surface haute | #FFFFFF | #24253B | #141219 |
| Fond en retrait | #EAEAF8 | #090A14 | #000000 |
| Texte | #131426 | #F4F1F8 | #F4F1F8 |
| Texte secondaire | #585970 | #B8BBD3 | #B3ADBE |
| Action sans pochette | #4542AC | #54E5FF | #54E5FF |
| Sélection secondaire | #E9E0FF | #393057 | #393057 |

La signature va de l’indigo `#818CFF` au violet `#C09BFF`, puis au cyan `#54E5FF`. Ne pas placer du petit texte blanc sur ce dégradé. L’accent du morceau, celui du téléphone ou une teinte fixe peuvent remplacer la couleur d’action. Les indices des huit choix existants sont stables. Le mode dynamique est une source de couleur compatible avec les modes lumineux. La pochette et les fonds d’ambiance peuvent éclairer une partie du noir AMOLED.

### Échelle et profondeur

La grille est en dp. Les intervalles sont 4, 8, 12, 16, 24, 32 et 48. Les marges de référence sont de 20 sur téléphone et 32 sur écran large. Les rayons sont de 8, 12, 20, 28 et 36. La forme Control alterne 12 et 28. Les panneaux remontent avec un rayon supérieur de 36. La barre de navigation repose sur un socle de 28.

| Jeton | Valeur | Usage |
| --- | --- | --- |
| Rest | 0 dp | Surface pleine et feuille tonale |
| Card | 6 dp | Séparation des pochettes superposées |
| Focus | 18 dp | Grande pochette et détail |
| Glass | 24 dp | Rayon du flou de verre |
| Ambient | 52 dp | Rayon de la pochette d’arrière-plan |

Les deux derniers jetons désignent des rayons de flou. Désactiver les effets retire le verre et l’image floutée. Conserver une surface de substitution opaque pour les commandes, en particulier sur les appareils sans flou matériel pris en charge.

### Typographie

Google Sans Flex utilise un axe de largeur de 103 pour les titres et 100 pour le texte. Les couples taille et hauteur de ligne sont en sp.

| Style | Taille / ligne | Usage |
| --- | --- | --- |
| display | 36 / 42 | Destination |
| headline | 29 / 34 | Moment musical principal |
| title | 20 / 26 | Section et dialogue |
| body, bodyStrong | 16 / 24 | Lecture courante et valeur active |
| label | 14 / 20 | Boutons et onglets |
| caption | 12 / 16 | Détails et durées |
| overline | 11 / 16 | Catégorie courte |
| lyrics | 28 / 36 | Paroles synchronisées |

## Composition et interactions

- **Accueil**. Donner la priorité à la reprise puis au Flow. La courbe représente trois valeurs, premier titre, maximum et dernier titre. La position du maximum est illustrative. Sans tempo mesuré, afficher une ligne horizontale. Au-delà de 130 % de police, retirer les pochettes décoratives de cette carte pour laisser le texte respirer.
- **Bibliothèque**. Garder les choix de catégorie, le tri et les colonnes d’albums. Ramener la catégorie active dans la zone visible. Une nouvelle sélection produit un retour discret si l’utilisateur l’autorise.
- **Navigation**. Les quatre destinations partagent un indicateur. Utiliser une barre basse sur petit écran et un rail en largeur étendue. Ne pas déduire la disposition de l’orientation seule. La route secondaire conserve la dernière destination. Le glissement vers le détail s’inverse au retour.
- **Lecteur**. Le mini-lecteur partage sa pochette avec le grand lecteur. Le glissement vertical et le retour prédictif pilotent l’expansion. En largeur réduite, les commandes restent sous le contenu et défilent en cas de manque de place. Sur grand écran, placer les paroles, chapitres ou la file à côté. L’inclinaison des pochettes ne dépasse pas 3 degrés.
- **Paroles et file**. Mettre en avant la ligne active et conserver un contraste de lecture sur le texte à venir. Le repère de défilement est en dp. Ne pas confondre une ligne en cours de déplacement avec le titre actif. Conserver les commandes accessibles en dehors du balayage.
- **Réglages**. Réutiliser SwitchRow, SliderRow et CalmChip. Associer chaque option à sa page dans SettingsCatalog. Les chaînes françaises et anglaises vivent dans les ressources Android.
- **Messages**. CalmSheet utilise une poignée signature. CalmSnackbar conserve une région accessible polie. LoadingList présente une seule annonce. EmptyState indique une action possible. ErrorState garde une commande de nouvelle tentative.
- **Système**. Les widgets Glance utilisent WidgetColors et les dimensions de l’hôte. Conserver un rendu statique. La notification Media3 utilise le signe monochrome et les commandes de session. Android garde la maîtrise de sa mise en page. Wear OS reprend l’icône, le fond et l’accent. Garder l’écran ambiant économe et éviter les effets du téléphone sur la montre.

## Mouvement et performances

Prévoir 120 ms pour un retour immédiat, 220 ms pour la navigation et 320 ms pour une transition importante. Les sorties durent 70 % de l’entrée. La palette peut se fondre en 700 ms et la pochette ambiante en 620 ms. Le ressort de référence utilise un amortissement de 0,78 et une rigidité de 360. L’entrée par geste suit le doigt. Le ressort prend le relais au relâchement. Aucun mouvement de décor subordonné aux effets ne doit être nécessaire pour comprendre une action.

Le spectre se règle dans **Réglages → Apparence → Spectre audio**. Il est désactivé par défaut. Il lit le flux de PulseSource, déjà relié au PCM du lecteur, sans microphone. Le calcul utilise 1 024 échantillons, 32 bandes et un intervalle de 33 ms. L’affichage lit la dernière trame dans Canvas. Les livres audio, la pause, les effets désactivés et la réduction des animations empêchent l’abonnement du spectre. Le producteur partagé s’arrête 500 ms après le dernier abonné. Une sortie sans données PCM peut donner une zone silencieuse.

À 120 Hz, une image dispose de 8,33 ms. Ne pas forcer une cadence matérielle. Pour mesurer la fluidité, enregistrer les temps d’image sur appareil physique en mode de production, comparer 60 et 120 Hz sur la même bibliothèque, puis répéter sans effets. Mesurer la médiane, le 95e et le 99e percentile, les images tardives et la température. Pour les scénarios de référence, faire défiler la bibliothèque, déployer et fermer le lecteur, passer dix titres, réordonner la file, afficher le spectre et suivre les paroles. Un temps de FFT sur ordinateur ne valide pas cette cible.

## Accessibilité et réutilisation

Cibles tactiles de 48 dp au minimum pour le téléphone. Viser 4,5 pour 1 sur le texte courant et 3 pour 1 sur les repères graphiques utiles. Mesurer sur le fond composite final. Utiliser un rôle, un libellé et un état pour chaque action. Ne pas annoncer les barres du spectre. La réduction des animations doit supprimer les déplacements décoratifs et laisser un changement immédiat ou un fondu court. Respecter TalkBack, le facteur de taille du système et le réglage de vibration. Vérifier les écrans étroits à 180 % de taille de police.

Pour une autre application Synxio, reprendre les jetons de Fluid, la typographie, les composants sémantiques et les paires de contraste. Remplacer la source de couleur musicale par le contenu du produit ou la palette par défaut. Ne pas imposer de dépendance au lecteur, au stockage audio ni à Media3 au produit hôte. Le système est intégré à ce dépôt et ne constitue pas encore un module publié.

## Vérification reproductible

Utiliser JDK 21 et le SDK défini dans Gradle. Les tâches suivantes reprennent les variantes de développement et les contrôles du dépôt.

```sh
./gradlew :app:assembleGithubDebug :app:assemblePlayDebug :wear:assembleDebug
./gradlew :app:testGithubDebugUnitTest :app:testPlayDebugUnitTest :wear:testDebugUnitTest :wear-protocol:test
./gradlew :app:lintGithubDebug :app:lintPlayDebug :wear:lintDebug
./gradlew :app:testGithubDebugUnitTest -Psynxio.screenshots=true --tests '*ShowcaseScreenshots*'
```

La dernière commande régénère les images de démonstration du site avec des données fictives. Vérifier leur rendu avant publication. Contrôler aussi les masques du lanceur, les commandes Bluetooth, les widgets redimensionnés et les notifications sur appareil.
