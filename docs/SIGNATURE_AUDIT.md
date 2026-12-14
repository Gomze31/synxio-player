# Synxio 8.1 · Étude comparative et décisions

Analyse documentaire du 14 décembre 2026. Les limites de la deuxième colonne sont des hypothèses ergonomiques pour un lecteur local. Elles ne résultent pas d'une étude d’utilisateurs ou d’une mesure comparative des produits.

| Référence et point fort documenté | Risque pour un usage local | Choix Synxio |
| --- | --- | --- |
| [Spotify](https://support.spotify.com/sm-en/article/shuffle-play/) propose un mélange enrichi de recommandations. | Une recommandation introduite dans la file peut brouiller la distinction entre la sélection de l’utilisateur et la découverte. | La carte Flow affiche son parcours de tempo. « Voir les titres » permet d’examiner la sélection avant de lancer un titre. |
| [Apple Music pour Android](https://support.apple.com/en-qa/109355) fait suivre les paroles dans le temps. | Le suivi automatique peut interrompre une relecture manuelle. Les paroles ne sont pas toujours disponibles. | Suspendre le suivi pendant l’exploration, proposer une reprise explicite, conserver les fichiers locaux et le réglage de décalage. |
| [YouTube Music](https://support.google.com/youtubemusic/answer/6313542) utilise des extraits pour la découverte. | La prélecture pourrait interrompre le morceau en cours, consommer des données et déplacer l’attention. | Aperçu silencieux, pochette, durée et accès direct au morceau. Aucune lecture déclenchée par l’ouverture de la liste. |
| [TIDAL](https://support.tidal.com/hc/en-us/articles/17412130162961-HiRes-FLAC-audio) rend le format visible dans le lecteur. | Confondre le conteneur, le codec et la sortie Bluetooth conduirait à des promesses de qualité injustifiées. | Afficher un ensemble restreint de formats identifiés par le type MIME et annoncer « Fichier source ». Aucun badge de restitution haute résolution sans mesure. |
| [Poweramp](https://powerampapp.com/) propose des réglages fins et plusieurs formes d’égalisation. | De nombreuses commandes simultanées augmentent la densité et les erreurs de réglage. | Laisser les réglages avancés dans leur page, relever le contraste des pistes de curseurs et confirmer tactilement le relâchement. |
| [Samsung Music](https://www.samsung.com/au/support/apps-services/manage-tabs-samsung-music/) permet la personnalisation des onglets. | Des accès dont la position change automatiquement sont difficiles à retrouver. | Quatre destinations stables, catégories dans la bibliothèque, taille de grille et filtres indépendants. |
| [Android adaptatif](https://developer.android.com/develop/ui/views/animations/adaptive-refresh-rate) adapte la cadence aux contenus et aux capacités d’affichage. | Un rafraîchissement maximal forcé pour une liste statique augmente le coût énergétique. | Laisser l’ordonnanceur de l’écran gérer la cadence. Échantillonner le spectre indépendamment. Ne pas imposer de boucle de rendu à 120 Hz. |

## Audit des usages

| Zone | Problème relevé | Réponse et vérification |
| --- | --- | --- |
| Entrées de navigation | L’identité dépendait beaucoup du lanceur répété en tête d’écran. | Remplacer le logo répété par deux traits décalés. La forme fonctionne aussi en présence d’une autre couleur de pochette. |
| Accueil | La découverte demandait un engagement immédiat et la largeur d’une tablette agrandissait la colonne. | Présenter le Flow et la reprise à gauche de la bibliothèque de suggestions quand les contraintes le permettent. Tester le choix d’un morceau sans lancement préalable. |
| Verre et contraste | Une surface très translucide pouvait se confondre avec l’image. | Imposer une opacité minimale, préférer une surface pleine en grande police. Adapter l’exposition à la luminance de la pochette. |
| Mini-lecteur | Le geste et le bouton suivant donnaient des retours différents. | Retour de cran lors du saut de titre, cibles accessibles et commandes alternatives conservées. |
| Bibliothèque et playlists | Les favoris avaient la même géométrie que les autres rangées. | Appliquer une forme repliée aux favoris. Préserver la grille adaptable, les pochettes en mosaïque et les actions contextuelles. |
| Recherche | Un filtre précédent pouvait masquer des résultats d’une nouvelle requête. | Repartir sur toutes les catégories à la modification de la recherche. Afficher trois genres par ligne sur écran large. |
| Lecteur et file | Peu d’information sur ce qui suit. | Proposer le morceau suivant sur écran assez haut, afficher la durée des éléments après le titre courant seulement si elle est calculable. Les fondus et vitesses de lecture ne sont pas déduits. |
| Paroles | Le défilement programmé reprenait la main à chaque nouvelle ligne. | La commande de retour au suivi apparaît après un glissement manuel. Un toucher sur une ligne relance le suivi et borne le temps au début du titre. |
| Statistiques | Le résumé se confondait avec les listes de classement. | Regrouper période, temps, lectures et taille de la bibliothèque dans une surface distincte. |
| Audio | Le spectre se tassait sur les petits écrans. | Regrouper les bandes par maximum, ignorer les données non finies et libérer l’observation en pause. |
| Widgets et système | La forme de la commande de lecture était identique dans tous les états. | Modifier le contour au repos, garder les libellés, les commandes Media3 et la silhouette monochrome. L’écran de verrouillage est rendu par Android. |
| Montre | Pochette et défilement inutiles au repos, seuil de geste en pixels, titre journalisé. | Supprimer le défilement et le décodage de pochette en mode ambiant, utiliser un seuil en dp, retirer le titre du journal. Les commandes et le protocole restent compatibles. |

## Profils de vérification

- [HONOR Magic8 Pro](https://www.honor.com/fr/phones/honor-magic8-pro/) utilise un écran OLED adaptatif de 1 à 120 Hz. Essayer le mode noir et le mode sombre, les commandes à une main, le retour prédictif et le verrouillage pendant la lecture. Le mode noir réduit l’exposition et coupe la respiration du fond. Les dégradés ne transforment pas l’intégralité de l’écran en noir absolu.
- [Samsung Galaxy Tab S9 FE](https://www.samsung.com/hk_en/business/tablets/galaxy-tab-s/galaxy-tab-s9-fe-wifi-silver-128gb-sm-x510nzsatgy/) utilise un écran LCD de 10,9 pouces, jusqu’à 90 Hz. Préférer le graphite au noir si la luminosité gêne. Contrôler le rail, les deux volets, le partage d’écran, la rotation et la saisie avec clavier. Les seuils de disposition sont calculés en dp.
- [Samsung Galaxy Watch7](https://www.samsung.com/uk/business/watches/galaxy-watch/galaxy-watch7-44mm-silver-bluetooth-sm-l310nzsaeua/) utilise un écran Super AMOLED. Contrôler la lisibilité sur écran rond, le mode ambiant, la couronne et la reconnexion au téléphone. Les deux tailles doivent être vérifiées sur appareil avant une validation matérielle.

## Conditions de sortie

Aucune mesure de fluidité ne peut être extrapolée des seules spécifications de l’écran. Relever les temps d’image observés avec la cadence réellement active, la latence de démarrage à froid et à chaud, la mémoire PSS, les profils CPU et GPU ainsi que la dépense énergétique avec et sans effets. Répéter à volume et luminosité identiques. Les budgets théoriques par image sont de 16,67 ms à 60 Hz, 11,11 ms à 90 Hz et 8,33 ms à 120 Hz.

Sur appareil de test, effectuer une session longue avec verrouillage et déverrouillage, interrupteur Bluetooth, interruption audio et retour au casque, puis perte et retour de la liaison de la montre. Relever les commandes disponibles sur écran verrouillé, les reprises intempestives et les interruptions. Ne pas supprimer les données pour faire réussir une mise à jour.
