# Formulaire « Sécurité des données » — saveur play, version 7.0.0

Réponses proposées pour la Play Console (Contenu de l'application › Sécurité des données), rubrique par
rubrique. Elles décrivent la saveur **play** uniquement ; la saveur github (Discord Rich Presence,
téléchargement, mises à jour GitHub) n'est pas publiée sur Play. Les sources de chaque affirmation sont dans
`PERMISSIONS.md` et dans la politique de confidentialité ; **le propriétaire valide les catégories choisies
contre les définitions en vigueur de Google au moment de la soumission** (les catégories ci-dessous sont des
propositions prudentes, pas un avis juridique).

## 1. Collecte et partage — vue d'ensemble

| Question du formulaire | Réponse |
|---|---|
| L'appli collecte-t-elle ou partage-t-elle des données utilisateur requises ? | **Oui** (voir § 3 : des métadonnées de titres sont envoyées à des services tiers pour des fonctions facultatives) |
| Toutes les données sont-elles chiffrées en transit ? | **Réponse à choisir : Non** (réponse honnête et prudente). Toutes les requêtes vers les API du § 3 sont en `https://` et le trafic en clair est interdit vers ces domaines (`network_security_config.xml` : discord, github, last.fm, audioscrobbler, lrclib, deezer, radio-browser, musicbrainz, coverartarchive, listenbrainz). Mais le flux audio et le logo d'une webradio viennent du serveur de la station choisie, qui peut être en `http://` (le trafic en clair reste autorisé par défaut pour ne pas casser ces radios, `ArtworkProvider.radioLogo`). Si le propriétaire estime que ces flux ne sont pas des « données utilisateur » transmises par l'appli, « Oui » est défendable, mais « Non » ne peut pas être contesté |
| Les utilisateurs peuvent-ils demander la suppression de leurs données ? | **Oui, sans demande au développeur** : le développeur ne conserve aucune donnée ; l'utilisateur efface tout depuis Android (Effacer les données / désinstaller). Lien de la politique : à héberger (`PRIVACY_POLICY.md`) |
| Comptes | Aucun compte Synxio. Connexion facultative à Last.fm (identifiant + mot de passe envoyés à Last.fm, mot de passe non conservé) ou ListenBrainz (jeton) |
| SDK tiers de mesure, publicité, rapport de plantage | **Aucun** (dépendances : Media3, Room, Hilt, Compose, OkHttp, Coil, ML Kit Translate / Language ID, Play Services Cast et Wearable, NanoHTTPD, ZXing — aucune ne sert à la mesure ou à la publicité) |

## 2. Données qui restent sur l'appareil (non « collectées » au sens du formulaire)

Bibliothèque, playlists, favoris, notes, historique d'écoute, statistiques, analyses sonores, réglages, stations
favorites : stockés localement et jamais transmis au développeur. Jetons Last.fm / ListenBrainz et URL de
webhook Discord : chiffrés par le Keystore Android, exclus de la sauvegarde. Podomètre (
mode Course) : traité sur l'appareil, rien n'est envoyé.

## 3. Données transmises hors de l'appareil

Le développeur ne reçoit rien. Ces transmissions vont à des tiers, pour une fonction demandée par l'utilisateur
ou activée par défaut (paroles, informations de titres), et sont désactivables dans les Réglages.

| Catégorie Play proposée | Donnée | Destinataire | Finalité | Facultatif ? |
|---|---|---|---|---|
| Activité dans l'appli › Autres actions (titre, artiste, album, durée écoutés) | titre, artiste, album, durée du titre | LRCLIB | paroles synchronisées | oui (réglage activé par défaut) |
| Activité dans l'appli › Autres actions | titre, artiste, durée | MusicBrainz, Cover Art Archive | compléter les tags et pochettes manquants | oui (réglage activé par défaut ; automatique seulement hors réseau facturé à l'usage) |
| Activité dans l'appli › Autres actions | texte tapé dans l'éditeur de tags | Deezer | suggestion de tags | oui (à la demande) |
| Activité dans l'appli › Autres actions | recherche de stations ; logo des stations favorites (adresse IP vue par le serveur de la station) | radio-browser ; serveur de la station (http ou https) | trouver et afficher des webradios | oui (à la demande) |
| Activité dans l'appli › Historique des applis… (titres écoutés) | artiste, titre, album, heure d'écoute | Last.fm ; ListenBrainz | scrobbling | oui (désactivé par défaut) |
| Infos personnelles › Nom d'utilisateur / mot de passe | identifiant et mot de passe Last.fm (une fois), jeton ListenBrainz | Last.fm ; ListenBrainz | connexion au compte de l'utilisateur | oui (désactivé par défaut) |
| Activité dans l'appli › Autres actions | titre, artiste, album, année, format | salon Discord de l'utilisateur (webhook) | annonce du titre en cours | oui (désactivé par défaut) |

Déclaration suggérée pour chaque ligne : **partagé avec un tiers = oui** (le tiers est le service choisi) ;
traitement éphémère : **non** (conservé par le tiers selon sa politique) ; finalité **Fonctionnalités de
l'application** ; **pas de publicité, pas d'analyse**. Aucune donnée n'est « collectée » par le développeur.

## 4. Catégories explicitement NON collectées

Position (approximative ou précise) · contacts · agenda · SMS · journaux d'appels · photos et vidéos
(la saveur play n'a pas `READ_MEDIA_IMAGES` ; les images passent par le sélecteur système) · fichiers audio
(lus localement, jamais envoyés ; seules des métadonnées partent, § 3) · micro / enregistrements vocaux ·
informations financières · santé et forme physique (le podomètre du mode Course reste local, sans
identifiant) · identifiants publicitaires · journaux de plantage et diagnostics · historique de navigation ·
identifiants d'appareil envoyés au développeur.

## 5. Sécurité

- Pas de trafic non chiffré vers les API connues ; seules les autorités de certification du système sont
  approuvées (`network_security_config.xml`).
- Secrets chiffrés par le Keystore matériel, jamais en clair (`SecretStore`), exclus de la sauvegarde.
- Serveurs sur le réseau local (Cast, mode soirée) : liés à l'adresse Wi-Fi seulement, jeton aléatoire.
- Suppression des données : voir § 1.

## 6. Autres rubriques de la Play Console liées

- **Public cible** : tous publics, non destinée aux enfants.
- **Publicité** : l'appli ne contient pas de publicité.
- **Autorisations sensibles** : voir `PERMISSIONS.md` (alarmes exactes, reconnaissance d'activité, services de
  premier plan `mediaPlayback` et `dataSync|mediaProcessing`).
