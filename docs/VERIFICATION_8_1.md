# Qualification locale · Synxio Player 8.1.0

**14 décembre 2026 · Candidat de développement. Diffusion publique suspendue.**

Les rendus ont servi à revoir la composition des écrans et les états de lecture. Les résultats ci-dessous distinguent la couverture sur poste de développement des contrôles encore nécessaires sur les appareils.

## Vérifications après correction Lint

Les quatre cibles Debug ont été réanalysées avec Android Gradle Plugin 9.5.3. Les rapports GitHub, Play, Wear et synxio-design indiquent zéro erreur et zéro avertissement. Les avertissements de dépréciation du compilateur Kotlin et de Gradle sont distincts et restent visibles. Aucune nouvelle désactivation globale ni baseline Lint n’a été ajoutée.

| Suite | Réussis | Conditionnels ignorés | Échecs et erreurs |
| --- | ---: | ---: | ---: |
| GitHub | 1 205 | 110 | 0 |
| Play | 1 155 | 108 | 0 |
| Wear OS | 21 | 5 | 0 |
| Protocole | 19 | 0 | 0 |
| Kit | 7 | 0 | 0 |

Les trois APK Debug ont été assemblés. Les tests incluent l’affichage du choix partiel des images et le contrôle du manifeste Play fusionné. Les générateurs de captures sont exclus de ce décompte de réussites. Les ressources FR/EN comptent 1 797 clés partagées, 87 propres à GitHub et 18 sur montre. La dernière modification de ressources précise à Lint la langue française du fichier GitHub. Les binaires de production et les captures de la première passe sont antérieurs à cette mise à niveau.

Le catalogue utilise Kotlin 2.5.0. Les modules téléphone et montre conservent le niveau de langage 2.4 compatible avec le lecteur de métadonnées de Hilt 2.61. Les curseurs et le sélecteur d’heure utilisent les API Material 3 de la nouvelle BOM. Le [rapport de licences](LICENCES_8_1.md) décrit les 760 entrées contrôlées et les conditions de diffusion encore à vérifier.

### Exceptions locales documentées

- **Radios HTTP**. L’autorisation réseau en clair par défaut subsiste pour les serveurs de flux dont les domaines sont inconnus à la compilation. L’exception InsecureBaseConfiguration porte uniquement sur cette déclaration. Les domaines des API codés en HTTPS sont contrôlés par scripts/verify-signature.cjs. Les URL construites dynamiquement ou redirigées restent hors de ce contrôle. Un flux HTTP peut être intercepté ou modifié.
- **Wear**. La capacité android_wear_capabilities est découverte par nom par le Data Layer. Conserver cette ressource et exclure ce tableau précis du contrôle UnusedResources.
- **Pochettes**. Le chemin /sdcard/ est un alias historique reçu en entrée pour les URI de fichiers. L’exception SdCardPath s’applique à la liste des racines acceptées.
- **Préférences GitHub**. La restauration de la version de yt-dlp utilise le résultat booléen de commit(). L’extension KTX edit ne fournit pas ce résultat. L’exception UseKtx porte sur cette fonction.

Les contrôles matériels et la signature de publication restent ouverts. La branche ne déclenche aucun workflow de diffusion.

## Mesures initiales avant la correction Lint

Les résultats qui suivent concernent le commit 98bd4d4 et les binaires de cette première passe.

| Suite | Réussis | Ignorés | Échecs et erreurs |
| --- | ---: | ---: | ---: |
| Téléphone GitHub | 1 204 | 110 | 0 |
| Téléphone Play | 1 154 | 108 | 0 |
| Wear OS | 21 | 5 | 0 |
| Protocole téléphone et montre | 19 | 0 | 0 |
| Bibliothèque graphique | 7 | 0 | 0 |

Les cinq rendus de montre ont aussi été exécutés dans une passe dédiée avec les 21 autres tests Wear. Les deux variantes exécutent en partie les mêmes scénarios. Ne pas additionner ces résultats pour estimer le nombre de fonctionnalités couvertes. Les tests de captures sont conditionnés par une propriété Gradle. Les scénarios du générateur GitHub ont aussi été exécutés séparément avec cette propriété, avec les vues anglaises de la vitrine et les scénarios d’audit français. Les deux exemples de données ajustés en fin de revue ont été rejoués séparément. Les tests instrumentés AppLaunchTest exigent un appareil Android et restent à exécuter.

La galerie rassemble 61 rendus de démonstration français, dont 2 sur tablette et 5 sur montre. Elle inclut des modes clair et sombre, le texte à 180 %, des états de chargement, de refus de permission, d’erreur et de collection vide. La recherche avancée et l’éditeur de règles montrent désormais des données exploitables. Les captures ne couvrent pas chaque combinaison de dialogues, d’options ou de tailles. Les widgets du lanceur, les contrôles de verrouillage et les notifications dépendent de l’hôte Android. Leur rendu final reste à inspecter sur appareil.

Le contrôle de ressources a comparé 1 886 clés françaises et anglaises dans l’application et 18 dans Wear. Cela ne garantit ni la qualité de chaque traduction ni son ajustement sur toutes les largeurs. Les contrôles locaux couvrent également les références Web, les jetons partagés, les imports du kit et des motifs de secrets. Voir le [contrôle de publication](PUBLICATION_8_1.md) pour les limites de cet examen.

## Lint

Aucune erreur sur les quatre cibles examinées. GitHub affiche 120 avertissements et Play 203. Les rapports Wear et synxio-design ne signalent plus de problème. Sur Play, 92 alertes concernent des ressources inutilisées, dont des textes de mise à jour et de découpage utilisés uniquement dans la variante GitHub.

- Le flux HTTP reste autorisé par défaut pour les stations de radio sans HTTPS. Les domaines explicitement protégés par le fichier network_security_config.xml exigent HTTPS. Le contenu d’un flux en clair peut être observé et modifié en transit. Isoler ces flux avant tout durcissement global et contrôler les redirections avec un serveur de test.
- Les avertissements de taille de fenêtre concernent notamment la navigation, le lecteur et la détection de la disposition. Les simulations de grande largeur passent. Vérifier la rotation et le redimensionnement en cours de lecture sur la tablette avant de remplacer les mesures restantes.
- Les suggestions de pluriels, d’extensions Kotlin, de versions des dépendances et d’API récentes restent à traiter selon leur contexte. Conserver les ressources retrouvées par nom, dont la déclaration de capacité Wear. Les tests Compose historiques utilisent encore createComposeRule. Migrer leur ordonnanceur séparément pour requalifier le comportement asynchrone.
- Sur la montre, le manifeste désactive aussi explicitement la sauvegarde pour Android 11. Le répertoire vide de l’ancienne icône conditionnelle a été écarté de l’analyse.

## Coût du traitement audio

La sonde scripts/ProbeSignature.java a traité 10 000 fenêtres synthétiques de 1 024 échantillons à 48 kHz après 3 000 passages de chauffe. Elle mesure l’analyse spectrale du projet et le regroupement de 32 bandes en 16 maxima. Les valeurs sont contrôlées dans l’intervalle de 0 à 1. Sous JDK 21, pendant les compilations, la médiane observée était de 0,064 ms, le 95e centile de 0,216 ms et le 99e de 1,432 ms. Ces mesures dépendent de la charge du poste. Elles excluent le décodage, le rendu Compose, le GPU et la sortie audio.

Pour reproduire la sonde, compiler les classes GitHub Debug et synxio-design Debug, puis lancer `java -cp "<classes app><séparateur><classes design><séparateur><kotlin-stdlib.jar>" scripts/ProbeSignature.java`. Employer le séparateur de chemins de la plateforme.

## Construction et mise à jour

Les builds de production non signés comprennent quatre APK GitHub par architecture, un APK GitHub universel, l’APK Wear et le bundle Android Play. Les APK ont été contrôlés pour le nom de paquet et le numéro de version. Le bundle a été généré séparément après un échec lié au découpage par architecture dans la commande groupée. Son manifeste de base est présent. Aucune soumission à la console Play n’a été effectuée.

Le kit extrait dans un projet Gradle autonome a produit un AAR identique octet pour octet à celui du projet principal selon SHA-256. Ses sept tests ont également réussi hors du dépôt du lecteur. L’empreinte de l’AAR est `194d58419f999b12e671904471757864a251b98bcaaa18e1694d9bcf1f8a4212`.

Les trois APK Debug ont été vérifiés avec apksigner et aapt2. Ils portent le nom de paquet `fr.synxio.player.debug` et le code 20270301. Le certificat correspond au certificat de développement de la version 20270300 de référence pour le téléphone et la montre. Les éditions GitHub et Play Debug partagent le même identifiant et se remplacent sur le téléphone. Préférer la même variante pour vérifier une mise à jour.

La comparaison avec le commit 197e2af ne montre aucun changement des schémas de base de données, des DAO ou des fichiers de migration. Les binaires publics de référence 8.0.0 et les conditions de signature sont décrits dans le [contrôle de publication](PUBLICATION_8_1.md). La version de développement ne met pas à jour la version publique. Aucune installation, désinstallation, modification de bibliothèque personnelle, signature de diffusion ou publication n’a été effectuée.

## Qualification matérielle restante

Aucun appareil autorisé n’apparaissait dans `adb devices -l`. Il reste à exécuter les essais du [plan matériel](SIGNATURE_AUDIT.md) sur HONOR Magic8 Pro, Galaxy Tab S9 FE et Galaxy Watch7. La cadence soutenue, le temps de démarrage, la mémoire, le CPU, le GPU, la batterie, les interruptions, la lecture prolongée, le casque Bluetooth, la liaison Wear, la reprise après verrouillage et la conservation des données après mise à jour restent sans validation physique. Le script scripts/measure-device.ps1 prépare des relevés locaux. La validation de la distribution nécessite également une revue des licences et des signatures.
