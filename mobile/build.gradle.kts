plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.paparazzi)
}

// Come per l'orologio: google-services.json solo nelle build di sviluppo; la build di Play non lo ha (design 24/09).
if (file("google-services.json").exists()) {
    apply(plugin = libs.plugins.google.services.get().pluginId)
}

android {
    namespace = "it.pixelbox.cmwatch.mobile"
    compileSdk = 36
    defaultConfig {
        // Lo stesso dell'orologio: il canale di Wear OS unisce solo app con stesso pacchetto e stessa firma.
        applicationId = "it.pixelfarm.supervisor"
        minSdk = 33
        targetSdk = 36
        // Stesso pacchetto su Play per telefono e orologio: versionCode = release × 10 + fattore di forma
        // (1 telefono, 2 orologio), unici nella scheda e con l'orologio sempre sopra il telefono.
        versionCode = 51
        // Solo numeri in alto (Franz 31/10 21:38): cresce a ogni commit, uguale sul web; il commit resta in Informazioni.
        // Serve la storia intera: in CI il checkout ha fetch-depth 0. versionCode resta per Play.
        versionName = "0.2." + providers.exec { commandLine("git", "rev-list", "--count", "HEAD") }.standardOutput.asText.get().trim()
        buildConfigField("String", "GIT_COMMIT", "\"" + providers.exec { commandLine("git", "rev-parse", "--short", "HEAD") }.standardOutput.asText.get().trim() + "\"")
    }
    buildFeatures { compose = true; buildConfig = true }
    // Due distribuzioni (26/10, approvata da Franz alle 14:38 «Solo build Play»): `github` è la build delle release e di
    // ADB, con l'aggiornamento dentro l'app e REQUEST_INSTALL_PACKAGES (in src/github); `play` è il bundle per Play, che
    // vieta l'auto-aggiornamento fuori dallo store e quel permesso: niente controllo delle release, niente card.
    flavorDimensions += "dist"
    productFlavors {
        create("github") {
            dimension = "dist"
            buildConfigField("boolean", "SELF_UPDATE", "true")
        }
        create("play") {
            dimension = "dist"
            buildConfigField("boolean", "SELF_UPDATE", "false")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlin { jvmToolchain(17) }

    val keystorePath = System.getenv("KEYSTORE_PATH")
    signingConfigs {
        if (keystorePath != null && file(keystorePath).exists()) {
            create("release") {
                storeFile = file(keystorePath)
                storePassword = System.getenv("KEYSTORE_PASS")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASS")
            }
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            if (keystorePath != null && file(keystorePath).exists()) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }
    testOptions {
        unitTests.isReturnDefaultValues = true
        unitTests.isIncludeAndroidResources = true
        // Gli screenshot di Play (StoreShotsTest): -Pstore.shots=true e -Pstore.locale=it|en.
        unitTests.all { t ->
            // Il messaggio delle asserzioni nel log della CI (app-frecce-plancia-tablet-07-11): senza, si vedeva solo la riga.
            t.testLogging { exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL; events("failed") }
            t.systemProperty("store.shots", project.findProperty("store.shots")?.toString() ?: "false")
            t.systemProperty("store.locale", project.findProperty("store.locale")?.toString() ?: "it")
            // Tutti gli snapshot di giorno, senza golden da committare: -Pv3.day=true (docs/v3-giorno.md).
            t.systemProperty("v3.day", project.findProperty("v3.day")?.toString() ?: "false")
        }
    }
}

dependencies {
    implementation(project(":core"))
    implementation(project(":ui-tokens"))
    implementation(libs.core.ktx)
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.lifecycle.process)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3.expressive)
    implementation(libs.compose.material.icons)
    implementation(libs.qrcodegen)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)
    implementation(libs.coroutines.android)
    implementation(libs.coroutines.play.services)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.messaging)
    implementation(libs.play.services.wearable)
    implementation(libs.play.services.code.scanner)
    implementation(libs.wear.remote.interactions)
    implementation(libs.work.runtime)
    implementation(libs.glance.appwidget)
    implementation(libs.glance.material3)
    implementation(libs.media3.exoplayer)
    implementation(libs.media3.ui)
    // app-root-approva-07-12: la firma e la risposta del servizio di root sono oggetti JSON (Cmd.firma, CmdResult.risposta). È già
    // nell'APK tramite core: qui solo per vederla dal codice dell'app.
    implementation(libs.serialization.json)

    testImplementation(libs.junit)
    testImplementation(libs.coroutines.test)
    // I golden leggono una chiave di una fixture (contract/subagents-sample.json).
    testImplementation(libs.serialization.json)
}
