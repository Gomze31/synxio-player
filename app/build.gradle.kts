import java.security.MessageDigest
import java.util.Properties
import javax.inject.Inject

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

// Signature de publication. Les secrets vivent dans keystore.properties (non versionné) :
// jamais dans le dépôt. Sans ce fichier, seul le build debug est possible et un build
// release échoue explicitement.
val keystoreProperties = Properties().apply {
    val file = rootProject.file("keystore.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}
val releaseKeyPresent = keystoreProperties.getProperty("storeFile")
    ?.let { rootProject.file(it).exists() } == true
// Échappatoire explicite : un build release non signé, seulement si la clé est absente.
// Le module wear applique la même règle, par ex. `gradlew bundlePlayRelease -Psynxio.unsigned=true`.
val unsignedAllowed = !releaseKeyPresent && providers.gradleProperty("synxio.unsigned").orNull == "true"

android {
    namespace = "fr.synxio.player"
    // Les bibliothèques AndroidX et Compose de 2026 exigent de compiler contre l'API 37.2.
    compileSdk = 37
    compileSdkMinor = 2

    defaultConfig {
        applicationId = "fr.synxio.player"
        // 28 = Android 9 : première version qui comprend la lignée de signature v3.
        // En dessous, un APK signé par la nouvelle clé ne serait qu'une appli inconnue.
        minSdk = 28
        // 37 = Android 17, désormais stable. Vérifié sur appareil (MagicOS, API 37).
        targetSdk = 37
        // Version commune au téléphone et à la montre : gradle.properties racine.
        versionCode = providers.gradleProperty("synxio.versionCode").get().toInt()
        versionName = providers.gradleProperty("synxio.versionName").get()
        vectorDrawables.useSupportLibrary = true
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Le dépôt devient public, l'app peut donc chercher ses mises à jour ici directement
        buildConfigField("String", "UPDATE_REPO", "\"Gomze31/synxio-player\"")

        // Identifiant d'application Discord. Contrairement au client secret, il est
        // public par conception : il est embarqué dans tout client qui l'utilise.
        buildConfigField("String", "DISCORD_APPLICATION_ID", "\"1547937346253492415\"")

        // Scrobbling Last.fm : renseigne lastfmApiKey / lastfmSecret dans
        // ~/.gradle/gradle.properties. Vides = fonctionnalité masquée dans les réglages.
        // `providers.gradleProperty` : `project.properties` disparaît avec Gradle 10.
        val lastfmApiKey = providers.gradleProperty("lastfmApiKey").orNull.orEmpty()
        val lastfmSecret = providers.gradleProperty("lastfmSecret").orNull.orEmpty()
        buildConfigField("String", "LASTFM_API_KEY", "\"$lastfmApiKey\"")
        buildConfigField("String", "LASTFM_SECRET", "\"$lastfmSecret\"")
    }

    // Deux distributions, même applicationId : github (complète, mises à jour par les
    // releases) et play (conforme au Play Store). Les écarts passent par StoreFeatures.
    flavorDimensions += "store"
    productFlavors {
        create("github") {
            dimension = "store"
            isDefault = true
            buildConfigField("String", "STORE", "\"github\"")
        }
        create("play") {
            dimension = "store"
            buildConfigField("String", "STORE", "\"play\"")
        }
    }

    signingConfigs {
        create("release") {
            val storePath = keystoreProperties.getProperty("storeFile")
            val releaseRequested = gradle.startParameter.taskNames.any {
                it.contains("Release", ignoreCase = true) || it.contains("bundle", ignoreCase = true)
            }
            if (storePath != null && rootProject.file(storePath).exists()) {
                storeFile = rootProject.file(storePath)
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            } else if (releaseRequested && !unsignedAllowed) {
                // Aucune clé de secours : la clé de release est privée, elle vit dans
                // keystore.properties (local) ou dans les secrets GitHub (CI).
                throw GradleException(
                    "Clé de release absente : créer keystore.properties à la racine " +
                        "(voir docs/KEY_ROTATION.md)."
                )
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // -Psynxio.unsigned=true sans keystore.properties : artefact non signé, pour
            // vérification locale uniquement (jamais publiable).
            signingConfig = if (unsignedAllowed) null else signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = true
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    // Un APK par processeur en plus de l'universel, pour les builds release seulement : les
    // binaires natifs (Python, FFmpeg) sont regroupés dans l’APK universel.
    // La mise à jour intégrée choisit l'APK de l'appareil (ReleaseAssets). Sans effet sur l'App
    // Bundle de la saveur play, que Google Play découpe lui-même. Les builds debug restent universels.
    splits {
        abi {
            isEnable = gradle.startParameter.taskNames.any {
                it.contains("assemble", ignoreCase = true) && it.contains("Release", ignoreCase = true)
            }
            reset()
            include("arm64-v8a", "armeabi-v7a", "x86_64", "x86")
            isUniversalApk = true
        }
    }

    packaging {
        // youtubedl-android exécute Python et FFmpeg comme binaires depuis
        // nativeLibraryDir : ils doivent être extraits de l'APK à l'installation.
        jniLibs.useLegacyPackaging = true
        jniLibs.keepDebugSymbols += setOf("**/libffmpeg.so", "**/libffprobe.so")
        resources.excludes += setOf(
            "/META-INF/{AL2.0,LGPL2.1}",
            "META-INF/DEPENDENCIES",
            "META-INF/LICENSE*",
            "META-INF/NOTICE*",
        )
    }

    testOptions {
        // Log.w dans WearBridge : les stubs android.jar lèvent sinon « Stub! » en test JVM.
        unitTests.isReturnDefaultValues = true
        // Robolectric : ressources et manifeste Android disponibles pour les tests UI JVM.
        unitTests.isIncludeAndroidResources = true
        // Génération des captures de la vitrine (-Psynxio.screenshots=true), voir ShowcaseScreenshotsTest.
        unitTests.all { test ->
            val shots = providers.gradleProperty("synxio.screenshots").orNull == "true"
            test.systemProperty("synxio.screenshots", shots.toString())
            if (shots) test.outputs.upToDateWhen { false }
        }
    }

    bundle {
        // Langue choisie dans l'appli (AppLocale) : Play n'installerait que les ressources de la
        // langue du téléphone, l'autre langue resterait introuvable. Toutes les langues dans la base.
        language {
            enableSplit = false
        }
    }

    lint {
        disable.add("UnsafeOptInUsageError")
        error.addAll(listOf("MissingTranslation", "ExtraTranslation", "MissingQuantity"))
    }
}

/** Seuls les deux programmes vérifiés sont extraits. Aucune exécution pendant le build. */
@CacheableTask
abstract class SynxioNativeTools @Inject constructor(private val commands: ExecOperations) : DefaultTask() {
    @get:InputDirectory @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val bundles: DirectoryProperty

    @get:InputFile @get:PathSensitive(PathSensitivity.NONE)
    abstract val manifest: RegularFileProperty

    @get:OutputDirectory
    abstract val binaries: DirectoryProperty

    @TaskAction
    fun unpack() {
        val input = bundles.get().asFile
        val expected = (input.resolve("SHA256SUMS").readLines().filter { it.endsWith(".tar.xz") } +
            manifest.get().asFile.readLines()).associate {
            val (digest, name) = it.split("  ", limit = 2)
            name to digest
        }
        fun verify(file: File, name: String) {
            val digest = MessageDigest.getInstance("SHA-256").digest(file.readBytes())
                .joinToString("") { "%02x".format(it) }
            check(digest == expected[name]) { "SHA-256 incorrect pour $name" }
        }
        for (abi in listOf("arm64-v8a", "armeabi-v7a", "x86", "x86_64")) {
            val archive = input.resolve("$abi.tar.xz")
            verify(archive, archive.name)
            val dir = binaries.dir(abi).get().asFile
            dir.mkdirs()
            for (name in listOf("libffmpeg.so", "libffprobe.so")) {
                val file = dir.resolve(name)
                file.outputStream().use { output ->
                    commands.exec {
                        commandLine("tar", "-xOf", archive.absolutePath, name)
                        standardOutput = output
                    }
                }
                verify(file, "jni/$abi/$name")
            }
        }
    }
}

androidComponents.onVariants(androidComponents.selector().withFlavor("store" to "github")) { variant ->
    val bundlesDir = rootProject.layout.projectDirectory.dir("build/ffmpeg")
    val hashes = rootProject.layout.projectDirectory.file("native/binaries.sha256")
    val tools = tasks.register<SynxioNativeTools>("unpack${variant.name.replaceFirstChar { it.uppercase() }}Media") {
        bundles.set(bundlesDir)
        manifest.set(hashes)
    }
    variant.sources.jniLibs?.addGeneratedSourceDirectory(tools, SynxioNativeTools::binaries)
}

// Kotlin intégré à AGP 9 : plus de plugin kotlin-android, et jvmTarget suit
// compileOptions.targetCompatibility.
kotlin {
    compilerOptions {
        // Hilt 2.61 lit les métadonnées Kotlin jusqu’à la version 2.4.
        languageVersion.set(org.jetbrains.kotlin.gradle.dsl.KotlinVersion.KOTLIN_2_4)
        // UnstableApi de Media3 n'est pas un marqueur @RequiresOptIn : c'est du lint,
        // inutile de l'ajouter ici.
        optIn.addAll(
            "androidx.compose.material3.ExperimentalMaterial3Api",
            "androidx.compose.foundation.ExperimentalFoundationApi",
            "androidx.compose.foundation.layout.ExperimentalLayoutApi",
            "androidx.compose.animation.ExperimentalSharedTransitionApi",
            "kotlinx.coroutines.ExperimentalCoroutinesApi",
            "kotlinx.coroutines.FlowPreview",
            "kotlin.time.ExperimentalTime",
        )
    }
}

// PlayManifestPermissionsTest lit le manifeste fusionné playDebug : il doit exister avant
// les tests de la saveur play.
tasks.withType<Test>().matching { it.name.startsWith("testPlay") }.configureEach {
    dependsOn("processPlayDebugManifest")
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
    arg("room.incremental", "true")
}

// Robolectric (mode graphique natif) ne sait pas relire un jar situé dans un chemin contenant un espace
// (ex. C:\Users\Prénom Nom\.m2). Sur ces machines, définir -Psynxio.robolectricDir=<dossier sans espace>
// contenant les android-all-instrumented-*.jar : Robolectric y lit ses jars hors ligne.
tasks.withType<Test>().configureEach {
    (findProperty("synxio.robolectricDir") as String?)?.let { systemProperty("robolectric.dependency.dir", it) }
}

dependencies {
    implementation(project(":synxio-design"))
    coreLibraryDesugaring(libs.desugar.jdk.libs)

    implementation(libs.androidx.core.ktx)
    implementation(libs.appcompat)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)


    // ML Kit Translate (+ Task.await(), fourni avant par Firebase en transitif)
    implementation(libs.mlkit.translate)
    // Détection de la langue des paroles avant de les traduire
    implementation(libs.mlkit.language)
    implementation(libs.kotlinx.coroutines.play.services)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    // Synxio Flux : verre à flou réel (Android 12+) et palette Material 3 issue de la pochette.
    implementation(libs.haze)
    implementation(libs.haze.blur)
    implementation(libs.material.kolor)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.animation)
    implementation(libs.androidx.compose.foundation)
    // Polices Google téléchargées par le fournisseur des services Google Play : rien
    // d'embarqué dans l'APK, repli automatique sur la police système sans GMS.
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.work.runtime)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)
    // Baseline profile (app/src/main/baseline-prof.txt) installé au premier lancement, même hors Play.
    implementation(libs.androidx.profileinstaller)

    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.session)
    implementation(libs.androidx.media3.ui)
    implementation(libs.androidx.media3.common)
    implementation(libs.androidx.media3.cast)
    implementation(libs.play.services.cast.framework)

    // Montre Wear OS : état publié sur le Data Layer, commandes reçues en messages.
    implementation(project(":wear-protocol"))
    implementation(libs.play.services.wearable)
    // ListenableFuture.await() pour le MediaController ouvert depuis WearCommandService.
    implementation(libs.kotlinx.coroutines.guava)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.palette)

    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.glance.material3)

    implementation(libs.coil.compose)
    // Coil 3 ne charge plus le http seul : sans ce module, les logos des radios restaient vides.
    implementation(libs.coil.network.okhttp)
    implementation(libs.accompanist.permissions)
    // LGPL §6. Remplacer le JAR avant D8/R8 sans modifier les sources du lecteur.
    val replacement = providers.gradleProperty("synxio.jaudiotaggerJar").orNull
    if (replacement == null) {
        implementation(libs.jaudiotagger)
    } else {
        val jar = rootProject.file(replacement)
        require(jar.isFile && jar.extension.equals("jar", ignoreCase = true)) {
            "synxio.jaudiotaggerJar doit désigner un fichier JAR existant"
        }
        implementation(files(jar))
    }
    implementation(libs.okhttp)
    implementation(libs.kotlinx.serialization.json)
    
    // Synxio Party (Local Web Server & QR Code)
    implementation(libs.nanohttpd)
    implementation(libs.zxing)
    
    // Youtube DL et les outils natifs sont réservés à la variante GitHub,
    // le téléchargement depuis YouTube est interdit sur le Play Store.
    "githubImplementation"(libs.ytdlp.library)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    // Tests UI sur la JVM : Robolectric + Compose UI test.
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    // Test instrumenté (app/src/androidTest) : lancement de MainActivity sur appareil.
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.rules)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    // Tests de migration Room sur la JVM : vraie base SQLite, schémas exportés relus en JSON.
    testImplementation(libs.sqlite.jdbc)
}
