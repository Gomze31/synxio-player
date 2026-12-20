# Synxio Player sur Windows

## Première installation

Utiliser PowerShell 5.1 ou 7 à la racine du dépôt. Installer Git, GitHub CLI, JDK 21, Node.js 22+, Python 3.11+, curl, tar et le SDK Android avec platform-tools, plateforme 37.2 et Build Tools 36.0.0. Indiquer le chemin du SDK via ANDROID_HOME ou local.properties. Utiliser le wrapper Gradle du dépôt. Pour les chemins Windows contenant des espaces, si Kotlin échoue à ouvrir sa socket, choisir un dossier temporaire court sans espace avec la propriété JVM jdk.net.unixdomain.tmpdir.

Docker Desktop en mode conteneurs Linux avec WSL 2 sert à reconstruire FFmpeg. Au premier lancement, prévoir Internet pour Gradle, le NDK et les sources. Pour publier, connecter GitHub CLI avec `gh auth login`, vérifier les droits sur Gomze31/synxio-player, récupérer les tags puis synchroniser main sans écraser les changements locaux.

```powershell
.\synxio.ps1 Doctor
.\synxio.ps1 Fast
adb install -r dist/local/synxio-arm64-v8a-debug.apk
```

Doctor affiche les outils disponibles et vérifie aussi la connexion GitHub. Fast fonctionne avec les ressources déjà en cache sans connexion GitHub. Les builds debug utilisent fr.synxio.player.debug avec leurs propres données. Conserver l'installation de production.

## Commandes

| Commande après .\synxio.ps1 | Effet |
| --- | --- |
| Fast | APK GitHub ARM64 dans dist/local. Pour un émulateur, ajouter --abi x86_64. |
| Dev | APK GitHub debug universel dans dist/local, débogueur et Logcat disponibles. |
| Dev --module wear | Montre seule dans wear/build/outputs/apk. |
| Dev --module play | Variante Play seule dans app/build/outputs/apk. |
| Dev --module all | Les trois APK de développement. |
| Test | Détection de secrets connus, traductions, tests Python, inventaire de dépendances, licences, Lint, tests JVM et Robolectric. |
| Native | Reconstruit les quatre ABI avec le NDK r29 dans Docker. |
| Clean | Nettoie les quatre modules puis reconstruit les trois variantes debug sans Build Cache. Utiliser Native en complément pour repartir des sources natives. |
| Gallery | Génère la galerie Android locale dans dist/aurora/index.html avec des données de démonstration. |
| Benchmark | Mesure les tâches universelles avec une méthode Kotlin temporaire dans les sources debug. Résultats dans build/benchmark.csv. |
| Package | Contrôles complets, APK et AAB optimisés non signés, sources et reçu de contrôle. |
| Version --bump minor --channel beta | Crée un commit local avec version et notes, sans tag. |
| Release --bump auto --channel dev --signer github | Prépare une version de développement signée. Pousse main pour la signature, sans publication. |
| Publish --bump auto --channel stable --signer github | Prépare et publie une stable. À utiliser seulement pour une diffusion publique. |
| Resume --signer github | Reprend un lot contrôlé sur le même commit sans recompiler. Ajouter --publish pour publier. |

## Architecture et performances

Le point d'entrée PowerShell transmet les options à scripts/local/cli.py. common.py contrôle les processus, native_tools.py le cache natif, quality.py les contrôles, versioning.py les versions, delivery.py les paquets et la publication, signing.py et remote.py les deux modes de signature. Le code applicatif reste réparti entre app, wear, wear-protocol et synxio-design. La variante Play exclut le moteur de téléchargement. Les deux invocations Gradle de distribution isolent le découpage par ABI du bundle Play.

Sur le Ryzen 7 7800X3D, 8 cœurs, 16 threads et environ 31 Gio de mémoire utilisable, le démon Gradle dispose de 4 Gio et Kotlin de 2 Gio. Le plafond de 8 workers laisse de la marge aux tests et à Windows. Le parallélisme et le Build Cache étaient déjà actifs. Le script active le Configuration Cache pour les tâches compatibles. L'inventaire des dépendances lit le modèle Gradle à l'exécution et reste hors de ce cache. Voir les [pratiques Gradle](https://docs.gradle.org/current/userguide/best_practices_performance.html) et le [guide Android](https://developer.android.com/build/optimize-your-build).

| GitHub debug, secondes | Avant universel | Après universel | Fast ARM64 |
| --- | ---: | ---: | ---: |
| Réexécution complète | 106,65 | 67,87 | 61,21 |
| Second passage sans changement | 3,14 | 1,76 | 2,52 |
| Modification Kotlin | 17,06 | 13,64 | 13,46 |
| Retour au code initial | 14,45 | 11,74 | 11,78 |

Une série par configuration sur ce PC, chronométrée autour de gradlew.bat :app:assembleGithubDebug, dépendances et natifs présents. La réexécution force --rerun-tasks --no-build-cache, sans réinstaller le SDK. Le changement touche une condition dans HomeLayout.kt. Fast a réutilisé sept tâches en cache sur ce changement. Les mesures incluent les effets de chauffe du démon et ne garantissent pas les mêmes gains ailleurs. Fast réduit surtout le transfert vers le téléphone, 161 Mo contre 302 Mo. Garder la même ABI entre deux itérations. La compression et la réduction R8 restent réservées aux besoins de la distribution.

Le cache natif sous %LOCALAPPDATA%/SynxioPlayer/native dépend de la recette et des empreintes. Deux conteneurs au maximum utilisent chacun cinq CPU. Les huit exécutables FFmpeg et FFprobe reconstruits localement ont correspondu aux empreintes de native/binaries.sha256. Une distribution recontrôle les archives, les licences et les fichiers embarqués. Le cache ne contient aucune clé de production.

## Versions et signature

Partir d'un commit propre. Les options --bump patch, minor ou major démarrent un cycle. Avec auto, une stable avance au correctif suivant, une préversion avance dans son canal ou passe au canal supérieur. Chaque étape augmente le versionCode commun au téléphone et à la montre. L'ordre est dev.1, dev.2, beta.1, beta.2, stable. Publish sans options de version vise la stable. Une version déjà préparée et non étiquetée du canal choisi est réutilisable en omettant --bump. Les notes viennent des sujets de commits depuis le dernier tag ou d'un fichier UTF-8 indiqué avec --notes lors de la création de version. Relire le CHANGELOG avant diffusion.

La signature locale par défaut demande le mot de passe dans le terminal. Elle nécessite les fichiers synxio-release-2.jks et synxio.lineage dans le dossier synxio-keys du profil Windows. Sans mot de passe, garder ces fichiers et les secrets GitHub existants. Ne jamais substituer une clé debug ou l'ancienne clé. Gradle ne signe aucune production.

Avec --signer github, le PC pousse le commit contrôlé sur main puis transfère les six APK et le bundle dans un brouillon GitHub temporaire accessible aux collaborateurs autorisés. Le propriétaire déclenche la signature par GitHub CLI. Le workflow vérifie l'empreinte du ZIP puis utilise les secrets existants. Le PC compare le contenu de chaque paquet, vérifie le certificat de production, la signature APK v3 et les entrées signées du bundle avant de supprimer le brouillon technique. Le transfert requiert GitHub et peut prendre plusieurs minutes. Aucune compilation Android dans Actions.

## Distribution et reprise

Dans dist/vVERSION/COMMIT, unsigned contient les entrées, verified.json leurs empreintes et celles des sources, signed les sorties, github les fichiers publics et SHA256SUMS.txt. Le bundle Play reste local après signature. Sauvegarder ce dossier jusqu'à la fin de la diffusion.

Publish contrôle la progression du tag et du versionCode, pousse le tag annoté et main de manière atomique puis prépare un [brouillon GitHub](https://cli.github.com/manual/gh_release_create). L'APK universel arrive en premier pour les anciens clients. La publication exige la correspondance des notes et de toutes les empreintes distantes. Les préversions restent exclues de latest. En cas d'interruption, conserver le commit, les tags, le brouillon et les fichiers locaux. Reprendre avec Resume --signer github --publish. Une différence de contenu exige une inspection. Ne jamais déplacer un tag publié. Après une coupure au dernier appel, vérifier la release distante avant de réessayer.

La version installée choisit le canal. Une stable consulte latest, une bêta accepte aussi les stables, une dev accepte les trois canaux. Installer volontairement la préversion signée pour changer de canal. Le client GitHub contrôle notamment URL, taille, SHA-256 et signature du paquet. Pour valider une migration sur téléphone de test, installer la stable, créer une playlist et un signet de livre audio, puis installer l'APK signé plus récent avec adb install -r et contrôler ces données. Ne pas désinstaller l'application.

## GitHub Actions

Les anciens workflows ci.yml, native.yml, bump-version.yml et release.yml sont remplacés. quality.yml vérifie les demandes de fusion ou se lance manuellement, sans fabriquer d'APK. sign-only.yml répond uniquement à une commande manuelle. pages.yml publie le site lors des changements du site ou de sa configuration et sur demande.
