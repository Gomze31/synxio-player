
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

// Aucune clé de production dans la JVM Gradle ou son cache. La signature est une étape séparée.
if (gradle.startParameter.taskNames.any { it.contains("Release", ignoreCase = true) } &&
    providers.gradleProperty("synxio.unsigned").orNull != "true") {
    throw GradleException("Utiliser synxio.ps1 Release ou -Psynxio.unsigned=true pour un contrôle sans signature.")
}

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

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = null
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
