import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

// Même clé que le téléphone : le Data Layer exige applicationId et signature identiques.
val keystoreProperties = Properties().apply {
    val file = rootProject.file("keystore.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}
val releaseKeyPresent = keystoreProperties.getProperty("storeFile")
    ?.let { rootProject.file(it).exists() } == true
// Même échappatoire que le téléphone : -Psynxio.unsigned=true sans clé = release non signé,
// pour vérification locale uniquement (jamais publiable). Sans effet si la clé existe.
val unsignedAllowed = !releaseKeyPresent && providers.gradleProperty("synxio.unsigned").orNull == "true"

android {
    namespace = "fr.synxio.player.watch"
    compileSdk = 37
    compileSdkMinor = 2

    defaultConfig {
        applicationId = "fr.synxio.player"
        // 30 = Wear OS 3, première génération Galaxy Watch sous Wear OS.
        minSdk = 30
        // 34 = Wear OS 5 (Galaxy Watch 7 d'origine).
        targetSdk = 34
        versionCode = providers.gradleProperty("synxio.versionCode").get().toInt()
        versionName = providers.gradleProperty("synxio.versionName").get()
        vectorDrawables.useSupportLibrary = true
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
            signingConfig = if (unsignedAllowed) null else signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
        unitTests.isIncludeAndroidResources = true
        val shots = providers.gradleProperty("synxio.screenshots").orNull == "true"
        unitTests.all { task ->
            task.systemProperty("synxio.screenshots", shots.toString())
            providers.gradleProperty("synxio.robolectricDir").orNull?.let {
                task.systemProperty("robolectric.dependency.dir", it)
            }
            if (shots) task.outputs.upToDateWhen { false }
        }
    }
}

kotlin {
    compilerOptions {
        // Hilt 2.61 lit les métadonnées Kotlin jusqu’à la version 2.4.
        languageVersion.set(org.jetbrains.kotlin.gradle.dsl.KotlinVersion.KOTLIN_2_4)
        optIn.addAll(
            "androidx.compose.foundation.ExperimentalFoundationApi",
            "kotlinx.coroutines.ExperimentalCoroutinesApi",
        )
    }
}

dependencies {
    implementation(project(":synxio-design"))
    implementation(project(":wear-protocol"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.wear.compose.material3)
    implementation(libs.androidx.wear.compose.foundation)
    implementation(libs.androidx.wear.compose.navigation)
    debugImplementation(libs.androidx.wear.compose.ui.tooling)

    implementation(libs.androidx.wear)
    implementation(libs.androidx.wear.tiles)
    implementation(libs.androidx.wear.protolayout)
    implementation(libs.androidx.wear.protolayout.material3)
    implementation(libs.androidx.wear.protolayout.expression)
    implementation(libs.androidx.wear.complications.data.source.ktx)
    implementation(libs.androidx.concurrent.futures.ktx)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.navigation.compose)

    implementation(libs.play.services.wearable)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    testImplementation(libs.kotlinx.coroutines.test)
}
