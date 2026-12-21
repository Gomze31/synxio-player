# Synxio Player · Centre de réglages Aurora

## Périmètre et choix d’ergonomie

L’application est un lecteur Android local (MediaStore), avec radios, livres audio, playlists et intégrations facultatives. La refonte conserve les sept familles internes de réglages afin de maintenir les routes existantes, mais présente des destinations ciblées dans quatre groupes. La recherche ouvre la sous-section pertinente, notamment si un curseur dépend d’un interrupteur.

Les modèles d’organisation étudiés sont les [transitions de Spotify](https://support.spotify.com/dm/article/tracks-transitions/), les [préférences de qualité d’Apple Music sur Android](https://support.apple.com/en-gb/118295), la [séparation de la qualité des téléchargements chez Tidal](https://support.tidal.com/hc/en-us/articles/360003650917-Change-sound-quality-level) et la [compatibilité de l’égalisation selon la sortie chez Poweramp](https://forum.powerampapp.com/peq-kb/en_us/faq/equalizer-doesnt-work-r10/). Synxio reprend la séparation des domaines et les explications de compatibilité en utilisant ses propres composants Material 3 et les jetons Aurora.

Le profil affiché dans l’en-tête correspond à la bibliothèque locale et à son nombre réel de titres. Aucun compte Synxio ou serveur Jellyfin n’est configuré dans le code actuel. Les identifiants des services existants restent dans le stockage protégé.

## Organisation et effet des réglages

| Destination | Réglages et actions réellement raccordés | Conservation |
| --- | --- | --- |
| Apparence | Thème système, sombre, clair ou AMOLED, accent de la pochette/Android/fixe, effets de verre | DataStore et application immédiate via le thème. |
| Accueil et navigation | Sections de l’accueil, listes compactes, ajout rapide aux playlists, colonnes des albums | Préférences existantes, sans changement de format. |
| Lecteur et gestes | Teinte de la pochette, spectre, maintien de l’écran, geste de secousse | DataStore, service de lecture et contrôles de disponibilité. La secousse est proposée en présence d’un accéléromètre. |
| Accessibilité et langue | Taille du texte, réduction des animations, vibrations, langue | Thème, haptique et sélecteur de langue Android. |
| Lecture | Fondu, courbe, calage sur l’énergie, silences, reprise, télécommande casque, inactivité, immobilité, réveils | Moteur de lecture, paramètres persistants, alarmes existantes. Calage limité aux titres analysés. |
| Flow et lecture continue | Auto-DJ, aléatoire évitant les titres ignorés, restauration de file | Préférences du moteur de sélection et de lecture. |
| Son | Égaliseur, normalisation et analyse, niveau cible, plafond de volume | Effets et analyse existants. La fréquence nominale annoncée par Android est un indicateur de capacité, pas le taux effectif d’un fichier. |
| Paroles | Recherche en ligne, traduction | Comportement des paroles et permissions réseau existants. |
| Bibliothèque | Durée minimale, onglet initial, scan, réparation des tags, doublons, recherche avancée, métadonnées, analyse sonore, restrictions de charge, statistiques | Base Room et DataStore. Les autorisations d’images dépendent d’Android et de la distribution. |
| Services connectés | Last.fm si configuré, ListenBrainz, Discord, tests de jetons et annonces | Préférences existantes et coffre de secrets. Aucun jeton dans un export de préférences. |
| Audio et voiture | Appareils Bluetooth, comportement à la connexion/déconnexion, Galaxy Buds, spatialisation | Capacités réelles, autorisation Bluetooth et profils existants. |
| Widgets Android | Épinglage compact ou large | Lanceur Android compatible. |
| Téléchargements (distribution GitHub) | Qualité MP3 variable élevée, 192 ou 128 kb/s, taille des fichiers indexés dans Music/Synxio, accès au téléchargement | La qualité est injectée dans les arguments yt-dlp des prochains téléchargements. Un fichier existant reste intact. Pas de mode streaming simulé. |
| Confidentialité et stockage | Import/export JSON des préférences, sauvegardes complètes, historique, espace de cache, autorisations Android | SAF Android, validation du format et des bornes, transaction DataStore. Le nettoyage ne concerne que les pochettes et couleurs régénérables, afin de préserver les transferts, mises à jour et journaux en cours. |
| Mises à jour (GitHub configuré) | Recherche, téléchargement et vérification automatique dans l’écran de mise à jour existant | Politique de distribution existante. Le canal est déterminé par la distribution. |
| À propos | Version, licences, liens et diagnostic existant | Diagnostic et assistance existants. |

## Règles de persistance et de réinitialisation

Les clés DataStore existantes et le schéma SQLite sont conservés. Une réinitialisation utilise une édition atomique et limitée aux clés de la destination ou de la sous-section recherchée. Les actions sans préférence modifiable n’affichent pas de réinitialisation. Les clés des comptes, associations Bluetooth, favoris, playlists, historiques, signets et positions des livres audio sont conservées.

L’archive JSON a une version de format, une limite de 64 Kio et une liste blanche de valeurs typées. Le fichier ne contient ni identifiants de services, ni jetons, ni chemins personnels, ni données d’écoute. Les réglages d’apparence hérités sont résolus avant l’export. L’import affiche une confirmation et valide le contenu lors d’une transaction DataStore. Une valeur inconnue ou invalide entraîne le rejet de la transaction entière. Les réglages propres aux comptes et aux appareils connectés restent locaux. L’export des playlists, favoris et historiques reste accessible dans la sauvegarde complète.

Les options historiques sans consommateur actif ne sont pas réintroduites. Les fonctions de serveur Jellyfin, de transcodage et de débit de streaming nécessitent un moteur et un compte qui n’existent pas dans cette version. Les réglages des sources en ligne et du matériel conservent leurs vérifications de disponibilité.

## Catalogue détaillé

Chaque identifiant reste associé à un titre, une sous-section et des mots-clés. Le test de couverture contrôle les libellés des contrôles et les entrées du catalogue.

Le catalogue contient **81 entrées** avant filtrage des capacités et de la distribution.

| Famille interne | Sous-section | Réglages indexés |
| --- | --- | --- |
| Lecture | transitions | Fondu entre les morceaux · Courbe du fondu · Caler sur l'énergie · Ignorer les silences |
| Lecture | queue | Auto-DJ · Aléatoire sans les titres zappés · Reprendre la file au démarrage |
| Lecture | resume | Rembobinage automatique à la reprise · Reprendre au branchement du casque · Gestes du bouton de casque |
| Lecture | sleep | Arrêter après inactivité · Durée d'inactivité · Immobilité avant pause |
| Lecture | alarms | Réveils en musique |
| Son | eq | Ouvrir l'égaliseur complet |
| Son | normalize | Normaliser le volume · Niveau cible |
| Son | limit | Limiter le volume · Volume maximum |
| Bibliothèque | index | Durée minimale d'un titre · Onglet par défaut |
| Bibliothèque | tools | Relancer le scan · Atelier des tags · Supprimer les fichiers en double · Recherche avancée |
| Bibliothèque | metadata | Compléter en ligne · Lire les images des dossiers · Tout réanalyser |
| Bibliothèque | radio | Analyser le son des titres · Analyser seulement en charge |
| Bibliothèque | stats | Mes statistiques |
| Personnalisation | theme | Mode de thème · Couleur d'accent |
| Personnalisation | player | Fond teinté par la pochette · Maintenir l'écran allumé · Spectre audio · Secouer pour passer au titre suivant |
| Personnalisation | display | Personnaliser l’accueil · Listes compactes · Ajout rapide aux playlists · Colonnes de la grille d'albums |
| Personnalisation | accessibility | Taille du texte · Réduire les animations · Retour haptique |
| Personnalisation | motion | Effets visuels |
| Personnalisation | language | Langue de l'application |
| Personnalisation | widgets | Ajouter le widget compact · Ajouter le grand widget |
| Paroles | lyrics | Chercher les paroles en ligne · Traduire les paroles automatiquement |
| Connexions | lastfm | Scrobbling Last.fm |
| Connexions | listenbrainz | Scrobbling ListenBrainz · Jeton ListenBrainz · Vérifier le jeton |
| Connexions | discord | Statut d'activité Discord · Annoncer sur Discord |
| Connexions | cars | Mes voitures |
| Connexions | car-connect | Proposer le mode voiture · Lancer la lecture · Quoi lancer · Playlist · Ouvrir le mode voiture automatiquement |
| Connexions | car-disconnect | Quitter avec la voiture · Mettre en pause à la déconnexion |
| Connexions | buds | Correction auto de l'égaliseur · Double toucher · Triple toucher · À la connexion, si rien ne joue · Alerte batterie faible · Audio 360 · Réduction de bruit et son ambiant |
| Système et données | downloads | Qualité du MP3 · Ouvrir les téléchargements |
| Système et données | backup | Exporter les préférences · Importer les préférences · Sauvegarde et restauration · Historique de lecture |
| Système et données | updates | Rechercher une mise à jour |
| Système et données | maintenance | Permissions Android · Nettoyer les caches |
| Système et données | about | À propos de Synxio |

## Résultats de recette

- Chaîne locale Synxio exécutée avec succès en x86_64 et ARM64. Les deux APK de développement portent la version 9.0.1-debug et leur signature APK v2 a été vérifiée.
- Suite complète exécutée sur les distributions GitHub, Play, Wear et les modules partagés : 2 463 tests réussis, 237 ignorés, zéro échec. La dernière itération a ensuite passé 86 tests ciblés sur les réglages et l’archive de préférences (43 par distribution).
- Mise à jour du profil de recette 9.0.0-debug vers 9.0.1-debug, puis réinstallation du dernier APK : octets DataStore conservés, trois playlists, cinq associations, progression du livre audio et signet inchangés. Contrôle SQLite réussi.
- Sur émulateur : fondu de six secondes sauvegardé après redémarrage, remise à zéro de l’apparence sans perte du fondu, export JSON et restauration du fondu, rejet atomique d’un fichier invalide, nettoyage du seul cache régénérable, ouverture des permissions Android et mémorisation de la qualité MP3 128 kb/s après redémarrage.
- Les dix mesures d’analyse de volume du jeu de données de recette ont abouti. L’interface audio a affiché la fréquence nominale Android. Le changement de langue français/anglais, le très grand texte et la disposition tablette à deux colonnes ont été exercés.
- Seize captures montrent les écrans et les étapes de recette. Les contrôles nécessitant un appareil Bluetooth, un DAC physique, des identifiants externes ou un téléchargement réel n’ont pas été exercés sur matériel ou compte de production.

La compilation locale utilise le paquet de développement distinct et ne remplace ni l’APK officiel ni son certificat de signature.

Analyse statique finale : 0 erreur sur GitHub et Play (5 et 6 avertissements préexistants, principalement versions de dépendances et prise en charge ChromeOS). Les deux compilations locales et les tests ciblés finaux sont réussis.
