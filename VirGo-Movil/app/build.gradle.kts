import java.util.Properties

plugins {
    id("virgo.android.application")
    id("virgo.android.compose")
    id("virgo.hilt")
    alias(libs.plugins.kotlin.serialization)
}

// `055`: datos públicos del proyecto Firebase para push. No van en el repositorio: se leen de
// local.properties (virgo.firebase.*) o de variables de entorno (VIRGO_FIREBASE_*). Sin ellos, la app
// compila y funciona igual, solo sin notificaciones push.
val localProperties =
    Properties().apply {
        val file = rootProject.file("local.properties")
        if (file.exists()) file.inputStream().use(::load)
    }

fun firebaseValue(key: String): String =
    (localProperties.getProperty("virgo.firebase.$key") ?: System.getenv("VIRGO_FIREBASE_${key.uppercase()}"))
        .orEmpty()
        .replace("\"", "")

android {
    namespace = "mx.virgo.app"

    defaultConfig {
        applicationId = "mx.virgo.app"
        versionCode = 9
        versionName = "0.3.6"
        // Suite en dispositivo físico (spec 039): cada prueba arranca con los datos de la app borrados.
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        testInstrumentationRunnerArguments["clearPackageData"] = "true"
        buildConfigField("String", "FIREBASE_APP_ID", "\"${firebaseValue("appId")}\"")
        buildConfigField("String", "FIREBASE_API_KEY", "\"${firebaseValue("apiKey")}\"")
        buildConfigField("String", "FIREBASE_PROJECT_ID", "\"${firebaseValue("projectId")}\"")
        buildConfigField("String", "FIREBASE_SENDER_ID", "\"${firebaseValue("senderId")}\"")
    }

    val signingKeyStorePath = System.getenv("SIGNING_KEYSTORE_FILE")
    val signingKeyAliasEnv = System.getenv("SIGNING_KEY_ALIAS")
    val signingKeyPasswordEnv = System.getenv("SIGNING_KEY_PASSWORD")
    val signingStorePasswordEnv = System.getenv("SIGNING_STORE_PASSWORD")
    val releaseSigningMissing =
        listOf(signingKeyStorePath, signingKeyAliasEnv, signingKeyPasswordEnv, signingStorePasswordEnv)
            .any { it.isNullOrBlank() }
    val releaseBuildRequested = gradle.startParameter.taskNames.any { it.contains("Release", ignoreCase = true) }
    if (releaseBuildRequested && releaseSigningMissing) {
        throw GradleException(
            "Falta la firma de release: define SIGNING_KEYSTORE_FILE, SIGNING_KEY_ALIAS, SIGNING_KEY_PASSWORD y " +
                "SIGNING_STORE_PASSWORD. Release nunca se firma con la llave de debug (T026).",
        )
    }

    signingConfigs {
        if (!releaseSigningMissing) {
            create("release") {
                storeFile = file(signingKeyStorePath!!)
                storePassword = signingStorePasswordEnv
                keyAlias = signingKeyAliasEnv
                keyPassword = signingKeyPasswordEnv
            }
        }
    }

    buildTypes {
        // Permite tener la versión de prueba junto a la de Play en el mismo teléfono.
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            isDebuggable = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (!releaseSigningMissing) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    buildFeatures {
        buildConfig = true
    }

    testOptions {
        execution = "ANDROIDX_TEST_ORCHESTRATOR"
        unitTests {
            isIncludeAndroidResources = true
        }
    }
}

tasks.withType<Test>().configureEach {
    jvmArgs(
        "--add-exports=java.base/jdk.internal.access=ALL-UNNAMED",
        "--add-opens=java.base/java.io=ALL-UNNAMED",
    )
}

configure<io.gitlab.arturbosch.detekt.extensions.DetektExtension> {
    // The offline showcase must pass the same static gate as the production UI.
    source.setFrom(
        files(
            "src/main/java",
            "src/main/kotlin",
            "src/debug/kotlin",
            "src/test/java",
            "src/test/kotlin",
            "src/testDebug/kotlin",
            "src/androidTest/kotlin",
        ),
    )
}

dependencies {
    constraints {
        // AGP 9.5 alinea androidTest con la app; androidx.test.ext:junit 1.3.0 pide 1.2.0.
        implementation(libs.androidx.concurrent.futures)
    }
    implementation(libs.androidx.activity)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.core.splashscreen)
    // 043: mapa de salones cercanos (BSD-2, sin clave).
    implementation(libs.maplibre.android)
    implementation(libs.hilt.navigation.compose)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.timber)
    // 055: notificaciones push con Firebase Cloud Messaging.
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.messaging)
    // 056: etiquetado de fotos en el teléfono (ML Kit, modelo base incluido; sin red ni costo).
    implementation(libs.mlkit.image.labeling)

    implementation(project(":core:designsystem"))
    implementation(project(":core:common"))
    implementation(project(":core:domain"))
    implementation(project(":core:network"))
    implementation(project(":core:data"))
    implementation(project(":core:datastore"))

    testImplementation(project(":core:testing"))
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(libs.androidx.test.core.ktx)
    testImplementation(libs.compose.ui.test.junit4)
    debugImplementation(libs.compose.ui.test.manifest)

    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.core.ktx)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestUtil(libs.androidx.test.orchestrator)
    // Sin test-services, Orchestrator no puede borrar los datos de la app entre pruebas.
    androidTestUtil(libs.androidx.test.services)
}
