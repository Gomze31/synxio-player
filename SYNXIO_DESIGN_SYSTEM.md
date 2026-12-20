# Synxio Player · Aurora

Le paysage du Flow ouvre l’accueil. Les autres écrans laissent la première place aux pochettes et au texte. La navigation du téléphone et le mini-lecteur reposent sur une seule surface. Sur grand écran, le rail libère la zone de lecture et les panneaux peuvent cohabiter.

La scène du Flow est dessinée par `synxio-design/Aurora.kt`. La sélection détermine les crêtes et les étoiles. Le dessin est mis en cache et ne nécessite ni fichier graphique supplémentaire ni minuterie. Le tempo est calculé à partir de la musique et la courbe apparaît dans le détail de la sélection.

## Galerie locale

Dans PowerShell, exécuter `.\synxio.ps1 Gallery`, puis ouvrir `dist/aurora/index.html`. Ce mode utilise les composants Compose de production avec des données de démonstration isolées dans Robolectric. Les rendus ne reproduisent pas les barres du système, le matériel audio ou le flou GPU de tous les constructeurs. Les tests fonctionnels restent accessibles via `.\synxio.ps1 Test`.

## Architecture et frontières

| Couche | Fichiers et dépendances | Responsabilité |
| --- | --- | --- |
| Fondations | `synxio-design/src/main/java/fr/synxio/design/Signature.kt` | Valeurs, géométrie, seuils, calculs de mouvement, d’exposition et de niveau. Aucun modèle de média. |
| Composants Compose | `synxio-design/.../Components.kt` | SignatureMark, FoldSurface et SignalStrip. Dépend uniquement de Compose Foundation et UI. |
| Haptique Android | `synxio-design/.../haptics/SynxioHaptics.kt` | Traduit une intention en retour de la plateforme. L’appelant décide si les retours sont actifs. |
| Adaptation mobile | `app/.../ui/theme/calm` et `ui/design` | Typographie, Haze, tonalités Material, barres système, actions, listes, messages et champs. |
| Domaine musical | `ui/screens/home`, `ui/screens/player`, `playback/pulse` | Choix du morceau, file, Flow, synchronisation des paroles et analyse PCM. Rien de cela n’est nécessaire à un autre produit. |
| Adaptation Wear | `wear/.../watch/ui` et `wear-protocol` | Thème, écran rond, état ambiant, couronne, transport des commandes et reprise après déconnexion. |
| Adaptation Web | `site/assets/synxio.css` et `site/design/index.html` | Variables CSS, contrôles et exemple autonome. La feuille est également chargée sur le site bilingue. |

Le module Android peut être intégré comme projet Gradle ou comme AAR. Il ne contient pas les dépendances transitives de Compose. Pour l’AAR seul, le projet hôte doit déclarer son BOM Compose, Foundation et UI. La version utilisée est dans `gradle/libs.versions.toml`. Il ne s’agit pas d’un SDK iOS ou d’une publication Maven. Les noms historiques `CalmTheme` et `Onde` sont conservés dans le lecteur uniquement pour maintenir la compatibilité des écrans.

## Les huit systèmes

### 1 · Synxio Fluid Glass

`FluidGlass.opacity` reçoit le mode, la profondeur souhaitée, l’environnement typographique et la disponibilité du flou. La limite basse est 79 % en sombre et 81 % en clair. Une force non finie revient à la surface la plus opaque. Le verre redevient plein en grande police ou sans flou. Sur Android, `Modifier.glass` reçoit la source Haze et utilise une teinte de support. Le lecteur ne prend jamais son propre rendu comme source. Garder les contrôles critiques sur fond stable, même si les effets sont activés. Les widgets et la montre ne dépendent pas de Haze.

### 2 · Synxio Ambient Engine

La couleur de contenu est calculée une fois par illustration dans `ArtworkColors`. L’adaptateur Android transmet la luminance de la dominante à `AmbientEngine.exposure`. Une pochette claire reçoit moins d’opacité sur fond sombre. Le mode noir réduit encore l’énergie lumineuse et désactive la respiration. Le voile des paroles est renforcé. En l’absence d’illustration, le thème conserve ses rôles et évite un décodage de substitution. Toujours vérifier les pochettes blanche, noire, monochrome et très saturée. La valeur de luminance résume une image et ne garantit pas chaque pixel.

### 3 · Synxio Motion

Le geste vertical ouvre ou referme le lecteur, le geste horizontal change de piste. Une direction est choisie par geste. Le pager borne l’inclinaison à trois degrés. La transition entre onglets reste un fondu et un détail utilise un déplacement horizontal court. Les animations liées au toucher se terminent par un ressort. La réduction des animations coupe la rotation, l’observation du spectre et la respiration, et borne les fondus de navigation à 120 ms. Éviter les horloges globales qui recomposent la page.

### 4 · Synxio Flow

Les mix sont calculés localement. Le résumé affiche les valeurs de départ, de maximum et de fin. Le trait est horizontal si les données manquent. La carte et le bouton principal démarrent le mix. « Voir les titres » ouvre une feuille accessible sans modifier la file. Choisir un titre délègue sa lecture et l’ordre du mix à la couche musicale. Fermer la feuille ne change pas l’écoute. Le Flow de la file reste une action distincte de réordonnancement.

### 5 · Synxio Pulse

`Pulse.peak` conserve le maximum de chaque groupe d’échantillons au lieu de sauter des bandes quand la place manque. `SignalStrip` mesure sa largeur au dessin et lit son fournisseur sur cette même phase. Les valeurs non finies sont ignorées et les valeurs hors plage sont bornées. Le lecteur fournit un tableau déjà analysé. Une autre application pourrait fournir une courbe d’activité. La visualisation est facultative et décorative. Elle ne sert jamais de seul indicateur d’état.

### 6 · Synxio Adaptive Layout

Seuils de fenêtre en dp. En dessous de 600, privilégier la barre basse. À partir de 600, passer au rail. À partir de 840, réserver deux colonnes lorsque le contenu et la hauteur le permettent. L’accueil mesure sa zone disponible après les insets et la navigation. Il sépare Flow et reprise des suggestions si la zone atteint 840 × 480 dp. En grand lecteur, la part principale passe de 50 % à 47 %, puis 43 % à 1 200 dp. La recherche affiche trois genres par ligne sur grand écran. Le mode étroit renforce le contraste du texte du Flow sous 336 dp ou à plus de 130 % de police. La montre économise l’emplacement de l’illustration en mode compact. Ces règles dépendent de la fenêtre, sans liste blanche de fabricants.

### 7 · Synxio Components

Utiliser le monogramme pour une destination et la seule hiérarchie typographique pour une section. Les formes Control et Fold adoptent des rayons de 16 et 24 dp. Ne pas arrondir un conteneur entier si le texte touche son bord inférieur. Les boutons acceptent deux lignes et signalent la troncature. Garder une action claire pour sortir d’un état vide et une aide pour les erreurs. Les fréquences de l’égaliseur ont un libellé et une valeur accessible. Le format du titre vient du type MIME, sans inférence sur le périphérique de sortie.

### 8 · Synxio Haptics

`tap` confirme la commande, `tick` annonce un cran ou un saut, `release` accompagne la fin d’un réglage et `confirm` indique une action durable. Utiliser un seul retour par action. Aucun déclenchement dans une boucle de dessin, sur un changement automatique de titre ou en mode ambiant. Le réglage global du téléphone et celui de l’application sont respectés. La montre conserve le retour de sa commande favorite.

## Exemples pour une autre application

Dans le projet hôte, inclure le module, ses alias de catalogue Gradle et les plugins Android Library et Kotlin Compose.

```kotlin
// settings.gradle.kts
include(":synxio-design")
// build.gradle.kts du module consommateur
dependencies { implementation(project(":synxio-design")) }
```

Un panneau de données nommé par le produit hôte, sans import du lecteur.

```kotlin
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import fr.synxio.design.*

@Composable
fun ActivitySummary(label: String, data: () -> FloatArray) {
    FoldSurface(Signature.Graphite, Modifier.fillMaxWidth()) {
        Column {
            SignatureMark(Modifier.size(24.dp), Signature.Cyan)
            BasicText(label, style = TextStyle(color = Signature.Cyan))
            SignalStrip(Modifier.fillMaxWidth().height(40.dp), data)
        }
    }
}
```

Le libellé doit porter un résumé compréhensible sans la courbe. Pour les lecteurs d’écran, utiliser le rôle et la valeur de l’action, jamais une annonce à chaque changement d’échantillon.

```html
<link rel="stylesheet" href="synxio.css">
<section class="sx" data-theme="night">
  <article class="sx-card">
    <h2><span aria-hidden="true" class="sx-mark"></span> Documents</h2>
    <button class="primary">Ouvrir</button>
  </article>
</section>
```

Le Web et Android partagent les mêmes valeurs fondamentales. Après toute modification, vérifier les deux adaptateurs et la galerie. La galerie Web permet d’essayer les thèmes, les filtres, la transparence, l’échelle de données et les différents seuils.

## Protocole de validation

Exécuter les tests du module, les tests des deux distributions de téléphone, ceux de la montre et du protocole. Les captures n’évaluent ni les délais d’accès disque ni les performances du GPU. Les tests de compatibilité physique, le contrôle des signatures et les droits des dépendances restent des conditions de publication.

```sh
./gradlew :synxio-design:test :synxio-design:lintDebug :synxio-design:assembleRelease
./gradlew :app:testGithubDebugUnitTest :app:testPlayDebugUnitTest :wear:testDebugUnitTest :wear-protocol:test
./gradlew :app:testGithubDebugUnitTest --tests '*ShowcaseScreenshots*' :wear:testDebugUnitTest --tests '*WatchShowcase*' -Psynxio.screenshots=true
```

## Annexe · paramètres de référence de la phase 1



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
| Scène | #F6F7FC | #090B12 | #000000 |
| Carte | #FFFFFF | #171923 | #0B0A0E |
| Surface haute | #FFFFFF | #202333 | #141219 |
| Fond en retrait | #EAEAF8 | #10121C | #000000 |
| Texte | #131426 | #F4F4FA | #F4F4FA |
| Texte secondaire | #585970 | #BABED1 | #BABED1 |
| Action sans pochette | #4542AC | #22D3EE | #22D3EE |
| Sélection secondaire | #E9E0FF | #30284D | #30284D |

La signature va de l’indigo `#6366F1` au violet `#8B5CF6`, puis au cyan `#22D3EE`. Ne pas placer du petit texte blanc sur ce dégradé. L’accent du morceau, celui du téléphone ou une teinte fixe peuvent remplacer la couleur d’action. Les indices des douze choix existants sont stables. Le mode dynamique est une source de couleur compatible avec les modes lumineux. La pochette et les fonds d’ambiance peuvent éclairer une partie du noir AMOLED.

### Échelle et profondeur

La grille utilise des intervalles de 4, 8, 12, 16, 24, 32 et 48 dp. Les marges sont de 18 dp sur téléphone et 32 dp sur écran large. Les rayons sont de 8, 10, 14, 21 et 28 dp. La navigation flotte sur un socle de 24 dp.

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
| display | 34 / 40 | Moment musical principal |
| headline | 27 / 33 | Destination |
| title | 21 / 27 | Section et dialogue |
| body, bodyStrong | 16 / 24 | Lecture courante et valeur active |
| label | 14 / 20 | Boutons et onglets |
| caption | 13 / 18 | Détails et durées |
| overline | 11 / 16 | Catégorie courte |
| lyrics | 30 / 39 | Paroles synchronisées |

## Composition et interactions

- **Accueil**. Proposer le Flow puis la reprise, selon l’ordre choisi dans les réglages. La courbe représente trois valeurs, premier titre, maximum et dernier titre. La position du maximum est illustrative. Sans tempo mesuré, afficher une ligne horizontale. Au-delà de 130 % de police, retirer les pochettes décoratives de cette carte pour laisser le texte respirer.
- **Bibliothèque**. La loupe de la page Titres ouvre un index dans l’ordre du tri actuel. La saisie filtre les titres, artistes et albums hors du fil principal. Choisir un résultat positionne la liste sans modifier la file. Les albums et artistes basculent directement entre liste et grille. Ramener la catégorie active dans la zone visible. Une nouvelle sélection produit un retour discret si l’utilisateur l’autorise.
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

Pour une autre application Synxio, reprendre les jetons de Fluid, la typographie, les composants sémantiques et les paires de contraste. Remplacer la source de couleur musicale par le contenu du produit ou la palette par défaut. Ne pas imposer de dépendance au lecteur, au stockage audio ni à Media3 au produit hôte. Les briques indépendantes sont désormais regroupées dans le module local synxio-design.

## Monogramme Aurora

Le S et son éclat partagent un tracé sur 108 unités entre la bibliothèque Compose, les icônes adaptatives Android et Wear OS et le pictogramme monochrome de notification. Le système Android conserve le contrôle de la mise en page de la notification multimédia.

## Mises à jour Android

La distribution GitHub ouvre une page plein écran depuis **Réglages → Confidentialité et données → Mises à jour** ou depuis l’annonce au démarrage. La fiche de version reprend la surface graphite, la découpe Fold et le symbole Synxio. Le contenu reste défilable et sa largeur est limitée à 620 dp sur tablette.

Le cadran a trois états. Pendant la recherche ou le contrôle de signature, un arc mobile indique une attente de durée inconnue. Pendant un transfert mesurable, sa longueur suit les octets reçus et le pourcentage remplace le symbole. Au repos, le cercle est complet. Le titre reste lisible indépendamment de la couleur et le lecteur d’écran dispose de la progression. La réduction des animations coupe la rotation, l’onde et les déplacements.

L’action principale suit l’état réel du transfert. Fermer la page laisse le téléchargement actif tant que l’activité qui le porte est conservée. Annuler interrompt le transfert. Après vérification du fichier, Android demande la confirmation finale. Les captures de démonstration `update-offer-dark.png` et `update-progress-dark.png` utilisent des données simulées.

## Vérification reproductible

Utiliser JDK 21 et le SDK défini dans Gradle. Les tâches suivantes reprennent les variantes de développement et les contrôles du dépôt.

```sh
./gradlew :app:assembleGithubDebug :app:assemblePlayDebug :wear:assembleDebug
./gradlew :app:testGithubDebugUnitTest :app:testPlayDebugUnitTest :wear:testDebugUnitTest :wear-protocol:test
./gradlew :app:lintGithubDebug :app:lintPlayDebug :wear:lintDebug
./gradlew :app:testGithubDebugUnitTest -Psynxio.screenshots=true --tests '*ShowcaseScreenshots*'
```

La dernière commande régénère les images de démonstration du site avec des données fictives. Vérifier leur rendu avant publication. Contrôler aussi les masques du lanceur, les commandes Bluetooth, les widgets redimensionnés et les notifications sur appareil.
