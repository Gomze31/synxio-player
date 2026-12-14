# Identifiants et connexions de Synxio Player

La lecture locale fonctionne sans compte. Le README décrit les fonctions réseau sous « Connexion réseau minimale et désactivable ». L’autorisation Android d’accéder aux fichiers audio et les connexions aux services tiers sont indépendantes. Les chemins Kotlin ci-dessous partent de `app/src/main/java/fr/synxio/player/`.

## De l’interface à la requête

| Service | Établissement de la connexion | Requête ultérieure et déconnexion |
| --- | --- | --- |
| Last.fm | `data/lastfm/LastFmScrobbler.kt`, méthodes login et post. L’application signe un appel auth.getMobileSession avec les paramètres de l’application et envoie les identifiants en HTTPS. Elle extrait la clé de session et le nom du compte. Une session vide ou une erreur d’enregistrement fait échouer la connexion. | Les requêtes d’écoute utilisent le paramètre sk et une signature api_sig. Le mot de passe n’est pas écrit par ce chemin. logout retire la session puis purge la file locale des écoutes en attente après confirmation de l’effacement. |
| ListenBrainz | `data/listenbrainz/ListenBrainzScrobbler.kt`, méthodes validateToken et setToken. Le jeton saisi est élagué et transmis dans l’en-tête Authorization. La validation distingue un service inaccessible d’une réponse négative. | Un rejet 401 à l’envoi suspend les nouvelles tentatives avec cette valeur en mémoire. Un remplacement réussi conserve les écoutes en attente, l’effacement réussi les purge. En cas de changement de compte, retirer le jeton avant d’en saisir un autre pour éviter d’attribuer l’ancienne file au nouveau compte. |
| Discord | `data/repo/DiscordRepository.kt` vérifie la forme de l’URL du webhook. Toute l’URL doit être traitée comme un secret. | sendTest et announce publient vers ce webhook. La présence via client RPC est un chemin distinct dans `data/discord/DiscordPresenceRepository.kt`. |

## Stockage et limites

Dans `core/prefs/SettingsRepository.kt`, les écritures passent par putSecret. Le dépôt combine les préférences et les valeurs lues depuis SecretStore pour produire l’état utilisé par les clients. La migration des anciens champs est dans migrateOne. Les trois entrées sensibles sont la session Last.fm, le jeton ListenBrainz et l’URL Discord.

`core/prefs/SecretCodec.kt` utilise AES-GCM. `core/prefs/SecretStore.kt` gère la clé avec Android Keystore et stocke les valeurs chiffrées dans des préférences privées. Une erreur de Keystore empêche l’écriture, sans repli en clair. Le secret déchiffré peut être présent dans le cache mémoire et dans l’état utilisé par l’application. Éviter de journaliser cet état ou les requêtes. Les garanties matérielles dépendent du terminal.

Les paramètres Last.fm intégrés via BuildConfig sont distincts des sessions utilisateur. Une valeur embarquée dans un client distribué doit être considérée comme récupérable. Les certificats de signature des APK et leurs empreintes servent à vérifier l’origine des mises à jour. Ils n’authentifient pas un utilisateur auprès des services musicaux. Cette lecture du code n’a nécessité aucune connexion à un compte réel.
