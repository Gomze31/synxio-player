# Synxio Player · Revue Android du 17 décembre 2026

Base GitHub 8.3.0, révision `3b88ced`. Les changements concernent les parcours quotidiens sur téléphone, les réglages partagés et la compatibilité des tests Wear OS. La version 8.4.0 utilise le code Android 20270304. Les données de démonstration des captures sont fictives.

## Comparaison des parcours

| Référence | Point de comparaison | Choix pour Synxio |
| --- | --- | --- |
| [Spotify](https://newsroom.spotify.com/2023-02-27/save-your-favorite-songs-podcasts-and-more-with-spotifys-plus-button/) | L’action d’ajout donne accès à plusieurs destinations. | Un appui sur la destination suffit pour un ajout simple. Le mode « Plusieurs playlists » mémorise les choix pendant la recherche et propose une annulation groupée. |
| [Musicolet](https://play.google.com/store/apps/details?id=in.krosbits.musicolet) | Les commandes de playlist accompagnent la lecture locale, jusque dans les widgets et notifications. | Raccourci désactivable sur les lignes de titres et dans le lecteur. Les widgets et la notification restent inchangés. |
| [Smart AudioBook Player](https://play.google.com/store/apps/details?id=ak.alizandro.smartaudiobookplayer) | Le classement des livres distingue les écoutes commencées, à venir et terminées. | Filtres par état, ordre de dernière écoute dans « En cours », reprise directe et accès aux chapitres par la couverture. |

Comparaison documentaire des fonctions annoncées par les éditeurs. Aucun classement de qualité sonore ni chronométrage comparatif.

## Utilisation

- **Accueil** — Dans Réglages → Apparence → Personnaliser l’accueil, déplace les huit sections avec les flèches et masque celles qui ne servent pas. Enregistre pour appliquer. « Ordre par défaut » réaffiche toutes les sections. Les sections sans contenu restent absentes. Le lien de création de playlist reste accessible en bas. Sur grand écran, la disposition d’origine conserve les deux colonnes lorsque Flow est disponible. Un ordre personnalisé suit une seule liste.
- **Playlists** — Dans une playlist, « Ajouter des titres » propose les titres de la bibliothèque musicale qui ne figurent pas encore dans la playlist. Recherche par titre, album ou artiste, même sans les accents. Les morceaux sont ajoutés dans l’ordre des coches. Depuis la bibliothèque, un appui long sélectionne plusieurs morceaux. Le menu d’ajout permet de rechercher une destination ou de créer une liste à partir de la recherche.
- **Doublons** — L’ajout groupé ignore les répétitions. Une transaction Room regroupe les écritures. L’annulation utilise les identifiants des lignes insérées. En ajout direct, l’option existante d’ajout volontaire d’un doublon reste disponible.
- **Livres** — Le bouton de lecture reprend ou suspend le livre en cours. Un appui sur la ligne ouvre le détail, les chapitres et les signets. Le classement repose sur la progression enregistrée. Les podcasts restent dans une section distincte.
- **Affichage** — Douze accents fixes, couleurs de pochette ou système selon l’appareil, listes compactes et raccourci d’ajout réglable. Les préférences supplémentaires suivent la sauvegarde. Restaurer un ancien fichier laisse les nouveaux réglages inchangés.

## Contrôles et limites

| Domaine | Contrôles |
| --- | --- |
| Navigation et ergonomie | Captures Compose des destinations principales, bibliothèque, recherche, file, paroles, statistiques, outils, réglages, états vides et erreurs. Vues tablette et texte agrandi sur des scénarios dédiés. |
| Accessibilité | Libellés contextualisés des actions, sélection sémantique, commandes tactiles de 48 dp, flèches de déplacement, respect de la réduction des animations et tests de contraste clair, sombre et noir. |
| Performance | Index de recherche construit à la demande hors du fil principal. Pas de table de sélection de toute la bibliothèque tant qu’aucun titre n’est sélectionné. Aucune mesure de fluidité sur appareil physique. |
| Fiabilité | Tests de sélection entre recherches, ordre des titres, annulation en base avec titres antérieurs et postérieurs, état des livres, édition de l’accueil et compatibilité des sauvegardes. |
| À vérifier sur matériel | Lecture prolongée écran éteint, casque Bluetooth, interruption par appel, navigation TalkBack, reprise après arrêt du processus, Android Auto, Cast et montre associée. |

Les captures sont générées avec Robolectric dans `app/build/design-audit` via la tâche `:app:testGithubDebugUnitTest` avec `-Psynxio.screenshots=true --tests "*ShowcaseScreenshotsFrTest.audit_*"`. Le dossier de sortie est régénérable. Les tests de capture sont désactivés dans la suite courante.
