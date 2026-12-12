# Synxio Player — Politique de confidentialité / Privacy policy

Version 7.0.0 — [FR](#français) · [EN](#english)

> À renseigner avant publication / To fill in before publishing : adresse de contact
> (`[adresse e-mail de contact]`) et date d'effet (`[date]`). Le dépôt public du projet est
> <https://github.com/Gomze31/synxio-player> (les demandes peuvent aussi s'y faire par « Issues »).

---

## Français

Synxio Player est un lecteur de musique pour Android. Il lit les fichiers audio de votre appareil. **Il n'y a
ni compte Synxio, ni publicité, ni outil de mesure d'audience ou de rapport de plantage, et le développeur ne
dispose d'aucun serveur qui reçoive vos données.**

### Ce qui reste sur votre appareil

Tout ce qui suit est enregistré uniquement sur votre appareil :

- votre bibliothèque (liste des titres lus par Android), vos playlists, favoris, notes, historique d'écoute et
  statistiques (base de données locale) ;
- vos réglages et les stations de radio favorites ;
- les analyses sonores (tempo, tonalité, niveau), calculées sur l'appareil ;
- les jetons et clés que vous saisissez (Last.fm, ListenBrainz, webhook Discord), chiffrés par le Keystore
  Android ; ils sont exclus de la sauvegarde Android.

La sauvegarde automatique d'Android (`allowBackup`) peut copier la base de données et les réglages (hors
secrets) vers votre compte Google, selon les paramètres de votre téléphone. Le développeur n'y a pas accès.
La fonction « Sauvegarde » de l'app écrit un fichier à l'endroit que vous choisissez ; elle ne contient ni
jeton ni mot de passe.

### Ce qui peut sortir de l'appareil

L'application n'envoie des données que pour les fonctions ci-dessous. Les adresses des services d'API ci-dessous
sont en `https://`. Le flux audio et le logo d'une webradio viennent du serveur de la station, qui peut utiliser `http://`. Les services contactés sont des tiers ; ils appliquent leur propre politique de confidentialité.

| Fonction | Service contacté | Données envoyées | Par défaut |
|---|---|---|---|
| Paroles en ligne | LRCLIB (`lrclib.net`) | artiste, titre, album, durée du morceau | **activé** (Réglages › Paroles) |
| Informations en ligne sur les titres mal identifiés | MusicBrainz (`musicbrainz.org`) et Cover Art Archive (`coverartarchive.org`) | titre, artiste, durée | **activé** (Réglages › Bibliothèque) ; les analyses automatiques ne se font que sur réseau non facturé à l'usage |
| Recherche dans l'éditeur de tags | Deezer (`api.deezer.com`) | le texte que vous tapez | à la demande |
| Webradios | annuaire radio-browser (`*.api.radio-browser.info`) et le serveur de la station choisie | vos recherches de stations ; le flux audio, et le logo des stations favorites seulement, sont demandés au serveur de la station (adresse IP visible par elle) | à la demande |
| Scrobbling Last.fm | Last.fm (`ws.audioscrobbler.com`) | identifiant et mot de passe Last.fm (envoyés une seule fois, à la connexion ; le mot de passe n'est pas conservé), puis artiste, titre, album et heure d'écoute | **désactivé** |
| Scrobbling ListenBrainz | ListenBrainz (`api.listenbrainz.org`) | votre jeton, puis artiste, titre, album et heure d'écoute | **désactivé** |
| Publication dans un salon Discord | l'adresse de webhook que vous avez saisie (Discord) | titre, artiste, album, année et format du morceau en cours | **désactivé** |
| Traduction des paroles | Google ML Kit, sur l'appareil | le texte est traduit localement ; seul le modèle de langue est téléchargé par les services Google Play | **activé** (Réglages › Paroles) |

Les paroles, informations de titres, pochettes et scrobbles hors ligne peuvent être mis en attente puis envoyés
au retour du réseau. Désactiver une fonction dans les Réglages arrête les requêtes correspondantes.

Fonctions sur votre réseau local (aucun serveur du développeur) :

- **Google Cast** : l'application sert le morceau en cours au Chromecast choisi, sur votre réseau Wi-Fi, derrière
  un jeton aléatoire renouvelé à chaque session.
- **Mode soirée** (désactivé par défaut) : une page web sur votre réseau Wi-Fi permet à vos invités de voir et
  d'ajouter des titres ; elle n'utilise aucune ressource externe.
- **Montre Wear OS** : les commandes et l'état de lecture transitent par les services Google Play entre votre
  téléphone et votre montre appairée.

### Autorisations

Lecture des fichiers audio (fonction principale) ; notifications et services de premier plan (lecture, analyse
locale de la bibliothèque) ; alarmes exactes, accordées par vous dans les réglages Android (réveils musicaux) et
démarrage du téléphone (reprogrammer les réveils) ; reconnaissance d'activité (mode Course, podomètre
uniquement, sans localisation) ; Bluetooth (batterie des écouteurs, facultative) ; modification des réglages
système (définir une sonnerie, sur votre demande) ; accès réseau ; maintien du processeur éveillé et réglages
audio (lecture, égaliseur). Aucune autorisation de localisation, de contacts, de micro, d'appareil photo ni
d'accès à vos photos n'est demandée.

### Publicité, suivi, enfants

Aucune publicité, aucun suivi, aucun profilage, aucune vente ni partage de données avec des courtiers en
données. L'application n'est pas destinée spécifiquement aux enfants.

### Conservation et suppression

Le développeur ne conserve aucune donnée vous concernant. Pour tout effacer : Réglages Android › Applications ›
Synxio Player › Stockage › Effacer les données, ou désinstallez l'application. L'historique d'écoute peut aussi
être effacé depuis l'application (Réglages › Confidentialité et données › Historique de lecture › Effacer l'historique). Les données envoyées à Last.fm,
ListenBrainz ou Discord se gèrent auprès de ces services.

### Modifications et contact

Cette politique suit les versions de l'application ; toute évolution est datée dans ce fichier.
Version 7.0.0 — `[date]`.
Contact : `[adresse e-mail de contact]`.

---

## English

Synxio Player is a music player for Android. It plays the audio files stored on your device. **There is no Synxio
account, no ads, no analytics or crash-reporting tool, and the developer runs no server that receives your
data.**

### What stays on your device

Everything below is stored on your device only:

- your library (the track list read from Android), playlists, favourites, ratings, listening history and
  statistics (local database);
- your settings and favourite radio stations;
- audio analysis results (tempo, key, loudness), computed on the device;
- the tokens and keys you enter (Last.fm, ListenBrainz, Discord webhook), encrypted with the Android Keystore
  and excluded from Android backups.

Android's automatic backup (`allowBackup`) may copy the database and settings (secrets excluded) to your Google
account, depending on your phone's settings. The developer cannot access it. The in-app "Backup" feature writes
a file where you choose; it contains no token or password.

### What may leave your device

The app sends data only for the features below. The API addresses of the services below use
`https://`. A web radio's stream and logo come from the station's own server, which may use `http://`. The services
contacted are third parties with their own privacy policies.

| Feature | Service contacted | Data sent | Default |
|---|---|---|---|
| Online lyrics | LRCLIB (`lrclib.net`) | artist, title, album, track duration | **on** (Settings › Lyrics) |
| Online info for poorly tagged tracks | MusicBrainz (`musicbrainz.org`) and Cover Art Archive (`coverartarchive.org`) | title, artist, duration | **on** (Settings › Library); automatic background lookups run on unmetered networks only |
| Tag editor search | Deezer (`api.deezer.com`) | the text you type | on request |
| Web radio | radio-browser directory (`*.api.radio-browser.info`) and the chosen station's server | your station searches; the stream, and the logo of favourite stations only, are requested from the station's server (it sees your IP address) | on request |
| Last.fm scrobbling | Last.fm (`ws.audioscrobbler.com`) | Last.fm username and password (sent once, at sign-in; the password is not kept), then artist, title, album and play time | **off** |
| ListenBrainz scrobbling | ListenBrainz (`api.listenbrainz.org`) | your token, then artist, title, album and play time | **off** |
| Discord channel posts | the webhook address you entered (Discord) | title, artist, album, year and format of the current track | **off** |
| Lyrics translation | Google ML Kit, on device | text is translated locally; only the language model is downloaded, by Google Play services | **on** (Settings › Lyrics) |

Lyrics, track info, artwork and offline scrobbles may be queued and sent when the network returns. Turning a
feature off in Settings stops the matching requests.

Features on your local network (no developer server):

- **Google Cast**: the app serves the current track to the Chromecast you pick, over your Wi-Fi, behind a random
  token renewed each session.
- **Party mode** (off by default): a web page on your Wi-Fi lets guests see and add tracks; it loads no external
  resource.
- **Wear OS watch**: commands and playback state travel through Google Play services between your phone and
  your paired watch.

### Permissions

Reading audio files (main function); notifications and foreground services (playback, local library analysis);
exact alarms, granted by you in Android settings (music alarm clock) and phone start-up (to reschedule alarms);
activity recognition (Run mode, step detector only, no location); Bluetooth (earbuds battery, optional);
system-settings write access (set a ringtone, on your request); network access; keeping the processor awake and
audio settings (playback, equalizer). The app asks for no location, contacts, microphone, camera or photo
access permission.

### Ads, tracking, children

No ads, no tracking, no profiling, no sale or sharing of data with data brokers. The app is not specifically
aimed at children.

### Retention and deletion

The developer keeps no data about you. To erase everything: Android Settings › Apps › Synxio Player › Storage ›
Clear data, or uninstall the app. Listening history can also be cleared in the app (Settings › Privacy and data › Listening history › Clear history).
Data sent to Last.fm, ListenBrainz or Discord is managed with those services.

### Changes and contact

This policy follows the app's versions; every change is dated in this file.
Version 7.0.0 — `[date]`. Contact: `[contact e-mail]`.
