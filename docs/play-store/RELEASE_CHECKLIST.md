# Liste de publication Play Store — Synxio Player 7.0.0

**Rien n'est publié par ce dépôt.** Cette liste décrit ce qu'il restera à faire, le jour où le propriétaire
décide de publier. Cocher dans l'ordre. Chaque case dont la commande est donnée se lance depuis la racine du
dépôt, en PowerShell (`& .\gradlew.bat ... --console=plain`).

## A. Avant de construire

- [ ] Version : `synxio.versionName=7.0.0` et `synxio.versionCode` dans `gradle.properties` (tâche 7.3). Le
  `versionCode` doit être strictement supérieur à celui de toute version déjà envoyée sur Play.
- [ ] Branche `refonte-7.0` fusionnée selon la décision du propriétaire ; aucun tag posé par ce travail.
- [ ] Tests verts dans les deux saveurs :
  `testGithubDebugUnitTest testPlayDebugUnitTest assembleGithubDebug assemblePlayDebug`.
- [ ] `lintPlayRelease` sans erreur bloquante.
- [ ] `PlayManifestPermissionsTest` vert (aucune de `REQUEST_INSTALL_PACKAGES`, `USE_EXACT_ALARM`,
  `READ_MEDIA_IMAGES` dans le manifeste fusionné play).
- [ ] Renseigner dans `PRIVACY_POLICY.md` l'adresse de contact et la date d'effet (marqueurs
  `[adresse e-mail de contact]` / `[date]`).

## B. Signature et bundle

- [ ] Décider de la clé : **Play App Signing** (recommandé par Google) avec une clé d'**envoi** (upload key). La
  clé de signature des APK GitHub (`docs/KEY_ROTATION.md`) est épinglée par la mise à jour interne de la saveur
  github ; une appli installée depuis Play est signée par Google, donc ne se met pas à jour par l'APK GitHub et
  réciproquement. Choisir la clé d'envoi avant le premier envoi : elle ne se change qu'avec le support Play.
- [ ] Créer `keystore.properties` à la racine (non versionné) : `storeFile`, `storePassword`, `keyAlias`,
  `keyPassword`.
- [ ] Construire l'AAB signé : `& .\gradlew.bat :app:bundlePlayRelease --console=plain`
  → `app/build/outputs/bundle/playRelease/app-play-release.aab`.
- [ ] Vérification locale sans clé (AAB **non signé**, impossible à envoyer) :
  `& .\gradlew.bat bundlePlayRelease "-Psynxio.unsigned=true" --console=plain` (guillemets obligatoires :
  sans eux, PowerShell coupe l'argument au point).
- [ ] Langues dans un seul paquet : `bundle { language { enableSplit = false } }` doit rester dans
  `app/build.gradle.kts` (choix FR / EN dans l'appli ; `PlayBundleLanguagesTest` le vérifie).
- [ ] Vérifier le bundle (bundletool ou Android Studio › Analyze APK) : taille, absence de `youtubedl-android`
  et de son FFmpeg (réservés à la saveur github), permissions = tableau § 1 de `PERMISSIONS.md`.
- [ ] Récupérer `mapping.txt` du build `playRelease` et le conserver (désobfuscation des rapports Play).

## C. Fiche Play Console

- [ ] Créer l'application (langue par défaut : français), nom « Synxio Player », type Application, gratuite.
- [ ] Fiche principale : `LISTING_FR.md` ; traduction anglaise : `LISTING_EN.md`. Titre ≤ 30, courte ≤ 80,
  longue ≤ 4 000 caractères (déjà respectés).
- [ ] Icône 512 × 512 px, image de présentation 1 024 × 500 px (à produire).
- [ ] Captures d'écran téléphone (2 à 8, 16:9 ou 9:16) en français et en anglais ; captures tablette 7" / 10"
  si l'appli est proposée aux tablettes. À prendre sur un appareil avec la 7.0 et une musique libre de droits.
- [ ] Catégorie : Musique et audio. Coordonnées du développeur : e-mail (obligatoire).
- [ ] URL de la politique de confidentialité : héberger `PRIVACY_POLICY.md` tel quel (Markdown simple, FR + EN
  dans le même fichier), par exemple via GitHub Pages ou la vue brute du dépôt public.
- [ ] Contenu de l'application : sécurité des données (`DATA_SAFETY.md`, à valider contre les définitions en
  vigueur), classification du contenu (questionnaire IARC), public cible (hors enfants), annonces (aucune),
  application d'actualités (non), applications financières / santé (non).
- [ ] Déclarations de permissions sensibles (`PERMISSIONS.md`) : services de premier plan `mediaPlayback`,
  `dataSync`, `mediaProcessing` (vidéo de démonstration possible : lecture en arrière-plan, analyse de
  bibliothèque) ; alarmes exactes `SCHEDULE_EXACT_ALARM` (réveil musical, utilisateur-activé) ;
  reconnaissance d'activité (mode Course). Pas de `QUERY_ALL_PACKAGES`, pas de `READ_MEDIA_IMAGES`.
- [ ] Pays de distribution, tarification (gratuite), conformité Android Auto (catégorie média) si l'on souhaite
  l'annoncer.

## D. Test avant production

- [ ] Piste **test interne** : envoyer l'AAB signé, ajouter les testeurs, publier sur la piste interne
  uniquement.
- [ ] Installer depuis le lien de test, sur au moins un téléphone et une tablette : bienvenue → autorisation
  musique, lecture écran éteint, notification, alarme exacte (accorder puis refuser l'autorisation), mode Course
  (autorisation d'activité), Android Auto, Chromecast, montre, widgets, changement de langue.
- [ ] Rapport pré-lancement de la Play Console : corriger ou justifier chaque alerte.
- [ ] Piste test fermé / ouvert si exigé pour un compte développeur personnel récent (voir les conditions
  actuelles de Google).

## E. Mise en production (plus tard, sur décision du propriétaire)

- [ ] Notes de version : `docs/release-notes/v7.0.0.md` (résumé ≤ 500 caractères dans `LISTING_*.md`).
- [ ] Déploiement progressif (pourcentage) plutôt qu'à 100 %.
- [ ] Surveiller les ANR et plantages de la console les premiers jours ; le `mapping.txt` du § B sert à les lire.
- [ ] Ne publier la version github (APK + release GitHub) qu'après décision séparée : les deux distributions
  ont le même `applicationId` mais des signatures différentes.
