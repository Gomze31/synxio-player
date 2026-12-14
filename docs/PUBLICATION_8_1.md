# Contrôle de publication · 8.1.0

**État local uniquement.** Ne pas publier les APK de développement, les APK non signés ou le bundle non signé. La capacité à construire un paquet ne certifie pas la prise en charge d'une mise à jour.

## Construire les paquets sans signature

Après préparation des outils selon le [guide natif](../native/README.md), sur une copie sans clé de production, lancer deux commandes Gradle séparées à la racine du dépôt.

```powershell
.\gradlew.bat "-Psynxio.unsigned=true" :app:assembleGithubRelease :wear:assembleRelease
.\gradlew.bat "-Psynxio.unsigned=true" :app:bundlePlayRelease
```

La première commande active la génération par architecture. Dans une invocation commune, le module téléphone applique aussi ce découpage aux ressources Play et Gradle rejette les cinq jeux de ressources lors de la construction du bundle. La seconde commande laisse Play gérer le découpage. Ne pas réunir ces tâches dans une même invocation.

## Dépendances

Le [registre](dependencies-8.1.0.csv) couvre les composants Maven résolus des configurations de production GitHub (300), Play (291) et Wear (168). Les 759 entrées représentent 359 coordonnées distinctes. Les libellés de licence proviennent du POM résolu, du cache Gradle ou du POM parent. Ce registre ne couvre pas automatiquement les composants imbriqués dans des binaires natifs ou téléchargés après installation.

- La variante GitHub intègre deux modules `io.github.junkfood02.youtubedl-android` 0.18.1 qui déclarent GPL-3.0. Les quatre ABI utilisent désormais la [compilation native Synxio](../native/README.md), en dehors du graphe Maven. Les [preuves et points à valider](LICENCES_8_1.md) couvrent notamment FFmpeg et les composants Python. Les deux modules sont absents de la résolution Play.
- Les deux variantes de téléphone utilisent `com.github.Adonai:jaudiotagger:2.3.15`, sous LGPL 2.1 ou ultérieure. Vérifier les conditions applicables à cet artefact précis et les fichiers à fournir.
- Le registre contient aussi des conditions spécifiques à ML Kit et aux SDK Android. Les fichiers de la police Google Sans Flex sont accompagnés des documents OFL et de marque dans `app/src/main/assets/licenses`.
- MIT décrit le code propre du projet. Les licences déclarées ne constituent pas une attestation juridique, une analyse de vulnérabilités ou un inventaire exhaustif du contenu des bibliothèques natives.

Pour régénérer les coordonnées Gradle depuis un poste sans clé, lancer `./gradlew -Psynxio.unsigned=true -I scripts/release-inventory.gradle :app:signatureInventory :wear:signatureInventory`. Lancer ensuite `node scripts/audit-licenses.cjs` et examiner les différences dans `build/reports/dependencies` avant de mettre à jour le CSV.

## Sources accompagnant les binaires

Suivre le [guide de reconstruction](RELINK.md). Vérifier que les sources disponibles correspondent au code exact de chaque paquet, y compris les bibliothèques natives. Un registre Maven et des liens vers un projet amont sont insuffisants à eux seuls. La publication GitHub reste suspendue tant que le dossier de preuve natif n’est pas validé.

## Intégrité

Exécuter `node scripts/verify-signature.cjs`. Le script examine les fichiers suivis, certains motifs de secrets, les paires de langues, les dépendances interdites du module graphique, les couleurs du Web et les liens locaux. Il n’inspecte ni les secrets de GitHub Actions ni l'intégralité de l’historique. Une ancienne clé de développement publique est retirée du suivi. Ne pas l’utiliser en production. Les services qui requièrent un paramètre privé restent dépendants de la configuration de la compilation.

La release de référence est [v8.0.0](https://github.com/Gomze31/synxio-player/releases/tag/v8.0.0). Les APK publics arm64 et Wear ont été téléchargés et comparés aux condensats SHA-256 publiés. Leurs signatures sont valides et correspondent à l’empreinte épinglée. Les deux utilisent `fr.synxio.player` et le code 20270300. La version candidate utilise 20270301. Aucune clé de publication n’a été créée, substituée ou exportée.

## Sortie de la phase de test

1. Vérifier les artefacts effectivement signés avec le processus de rotation existant. Confirmer les identifiants, les ABI, le code croissant et la lignée acceptée par le système. Pour Play, vérifier la clé de signature de l’application gérée par la boutique.
2. Sur un appareil de qualification, relever les listes et préférences signifiantes de la 8.0.0, les conserver puis installer la mise à jour signée par le même circuit. En cas de rejet, conserver la version installée et diagnostiquer. Ne jamais contourner un rejet par une désinstallation ou un effacement.
3. Vérifier l’écoute après redémarrage, la reprise et la synchronisation entre appareils, sans modifier la bibliothèque réelle. Exécuter le [plan matériel](SIGNATURE_AUDIT.md). Le script `scripts/measure-device.ps1` peut relever des compteurs de diagnostic sans installer ni effacer. Les rapports restent locaux. Un relevé statique ne remplace pas un profilage.
4. Signer et diffuser exclusivement après revue des résultats physiques et des droits de distribution. Le workflow de release existant publie des fichiers, il ne doit pas servir de simple essai.
