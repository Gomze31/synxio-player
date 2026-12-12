# Permissions de Synxio Player 7.0.0

Source : `app/src/main/AndroidManifest.xml` (base commune), `app/src/play/AndroidManifest.xml` (retraits et
remplacement de la saveur play) et manifestes fusionnés `processGithubDebugMainManifest` /
`processPlayDebugMainManifest`. `PlayManifestPermissionsTest` (`app/src/testPlay`) relit le manifeste fusionné de
la saveur play et échoue si `REQUEST_INSTALL_PACKAGES`, `USE_EXACT_ALARM` ou `READ_MEDIA_IMAGES` y revient.

## 1. Saveur play (Google Play)

| Permission | Quand / comment | Justification (fonction utilisateur) |
|---|---|---|
| `READ_MEDIA_AUDIO` | demandée sur l'écran de Bienvenue | lire et lister les fichiers audio de l'appareil (MediaStore) : c'est la fonction principale |
| `READ_EXTERNAL_STORAGE` (`maxSdkVersion=32`) | Android 12L et moins | même fonction, avant l'existence de `READ_MEDIA_AUDIO` |
| `WRITE_EXTERNAL_STORAGE` (`maxSdkVersion=29`) | Android 9 et 10 seulement | suppression directe d'un fichier audio depuis l'appli (`MediaStoreScanner`) |
| `INTERNET` | à l'usage | paroles en ligne (LRCLIB), informations de titres (MusicBrainz, Cover Art Archive), recherche Deezer dans l'éditeur de tags, webradios, scrobbling Last.fm / ListenBrainz, webhook Discord (les trois derniers désactivés par défaut) |
| `ACCESS_NETWORK_STATE` | à l'usage | éviter les recherches en ligne automatiques sur réseau facturé à l'usage (`MetadataEnricher.isOnline`) |
| `FOREGROUND_SERVICE` + `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | pendant la lecture | `PlaybackService` (`foregroundServiceType="mediaPlayback"`) : la musique continue écran éteint |
| `FOREGROUND_SERVICE_DATA_SYNC` + `FOREGROUND_SERVICE_MEDIA_PROCESSING` | pendant une analyse de bibliothèque de plus de 50 titres | `SystemForegroundService` de WorkManager, `foregroundServiceType="dataSync\|mediaProcessing"` : l'analyse locale (tempo, tonalité, niveau) affiche une notification de progression. Android 15+ utilise `mediaProcessing`, les versions antérieures `dataSync` |
| `POST_NOTIFICATIONS` | Android 13+, demandée à l'usage | notification de lecture et de progression d'analyse |
| `WAKE_LOCK` | pendant la lecture | garder le processeur actif pendant la lecture (Media3) |
| `SCHEDULE_EXACT_ALARM` (sans borne de version, `tools:node="replace"`) | l'utilisateur l'accorde dans les réglages système | réveils musicaux à l'heure exacte. L'application vérifie `canScheduleExactAlarms()` ; sans l'autorisation, elle invite vers le réglage système et programme une alarme inexacte (`AlarmScheduler`, `ExactAlarmPolicy`). Une alarme inexacte ne permet pas de démarrer la lecture depuis l'arrière-plan (Android 12+) : appli fermée, le réveil sonne avec l'alarme du système dans une notification prioritaire, et l'action « Lancer la musique » démarre la lecture (`chooseAlarmRing`). Les réveils sont reprogrammés au démarrage de l'appli et au retour sur l'écran Réveils (`AlarmResync`), car retirer l'autorisation efface les alarmes exactes sans diffusion. `USE_EXACT_ALARM` et `USE_FULL_SCREEN_INTENT` ne sont volontairement pas déclarées : le réveil n'est pas la fonction principale de l'appli |
| `RECEIVE_BOOT_COMPLETED` | au démarrage du téléphone | reprogrammer les réveils après un redémarrage, un changement d'heure ou une mise à jour (`AlarmBootReceiver`) |
| `ACTIVITY_RECOGNITION` | Android 10+, demandée à l'ouverture de l'écran Course, jamais au démarrage | podomètre (`TYPE_STEP_DETECTOR`) du mode Course au tempo : la musique suit la cadence. Aucune localisation. Refusée, la cible de tempo se choisit à la main |
| `MODIFY_AUDIO_SETTINGS` | à l'usage | égaliseur et effets audio |
| `BLUETOOTH_CONNECT` | Android 12+, demandée depuis la carte Galaxy Buds des réglages (facultative) | afficher la batterie et le codec des écouteurs Bluetooth (`BudsMonitor`) |
| `BLUETOOTH` (`maxSdkVersion=30`) | Android 11 et moins | même fonction avant `BLUETOOTH_CONNECT` |
| `WRITE_SETTINGS` | accordée par l'utilisateur via l'écran système `ACTION_MANAGE_WRITE_SETTINGS` | « Définir comme sonnerie » (`RingtoneHelper`) ; sans cette déclaration, l'écran système ne propose pas l'autorisation |

Retirées de la saveur play (`app/src/play/AndroidManifest.xml`) : `REQUEST_INSTALL_PACKAGES`, `USE_EXACT_ALARM`,
`READ_MEDIA_IMAGES`.

Images : sans `READ_MEDIA_IMAGES`, il n'y a pas de sélecteur de photos de remplacement. L'option des réglages qui
autorise la lecture des pochettes posées dans les dossiers (`cover.jpg`, `folder.jpg`) n'apparaît pas en play
(`StoreFeatures.BROAD_IMAGE_ACCESS`, `SettingsRoutes`) ; sur Android 13+, ces images restent invisibles pour la
cascade de pochettes. Les pochettes intégrées aux fichiers, celles de MediaStore et celles trouvées en ligne
s'affichent normalement.

Bloc `<queries>` : la saveur play retire `com.discord` et l'intention `IDiscordRpcService`
(`tools:node="remove"`, Discord Rich Presence coupée par `StoreFeatures.DISCORD_RPC = false`) ; il reste
`com.samsung.android.app.watchmanager` (raccourci vers les réglages des Galaxy Buds). Visibilité de paquets
nommés seulement, pas `QUERY_ALL_PACKAGES`. `PlayManifestPermissionsTest` vérifie le retrait dans le manifeste
fusionné.

Services exportés : `PlaybackService` (Android Auto, Assistant, Media3), `PlaybackTileService` (tuile des
Réglages rapides, protégé par `BIND_QUICK_SETTINGS_TILE`), `WearCommandService` (Wearable Data Layer, chemin
`/synxio/cmd` filtré), récepteurs de widgets, `ArtworkProvider` (pochettes en lecture seule), `AlarmBootReceiver`
et `MediaButtonReceiver`.

## 2. Saveur github (distribution directe, hors Play)

Mêmes permissions que ci-dessus, avec ces différences :

| Permission | Saveur github | Raison |
|---|---|---|
| `REQUEST_INSTALL_PACKAGES` | oui | installer les mises à jour téléchargées depuis les releases GitHub |
| `USE_EXACT_ALARM` | oui | alarme exacte accordée d'office sur Android 13+ |
| `SCHEDULE_EXACT_ALARM` | oui, `maxSdkVersion=32` | alarme exacte avant Android 13 |
| `READ_MEDIA_IMAGES` | oui (facultative) | images de pochette posées dans les dossiers |

Fonctions propres à la saveur github, absentes de play : téléchargement audio (yt-dlp), découpe d'un titre,
pochettes posées dans les dossiers (`cover.jpg`, `folder.jpg`, Android 13+), mises à jour GitHub, Discord Rich
Presence (client Discord installé).

## 3. Contrôle

- Saveur play : `testPlayDebugUnitTest` (`PlayManifestPermissionsTest`, `StoreFeaturesPlayTest`).
- Saveur github : `testGithubDebugUnitTest` (`StoreFeaturesGithubTest`).
