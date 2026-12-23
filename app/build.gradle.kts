import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.kapt")
    id("com.google.dagger.hilt.android")
    id("app.cash.paparazzi")
}

val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) {
        file.inputStream().use(::load)
    }
}

// Configuracao local: primeiro o local.properties (maquina do desenvolvedor),
// depois a variavel de ambiente (secret do GitHub Actions). Nada vai para o Git.
fun localConfig(name: String, default: String = ""): String =
    localProperties.getProperty(name)?.takeIf { it.isNotBlank() }
        ?: System.getenv(name)?.takeIf { it.isNotBlank() }
        ?: default

android {
    namespace = "com.xateenergia.vendedoresminum"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.xateenergia.vendedoresminum"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // Calculo de rota: google (padrao) ou simulado. A chave do Google vem do
        // local.properties ou do secret GOOGLE_MAPS_API_KEY; vazia, o app abre
        // sem navegacao pelo Google.
        val googleMapsApiKey = localConfig("GOOGLE_MAPS_API_KEY")
        resValue("string", "routes_provider", localConfig("ROUTES_PROVIDER", "google"))
        resValue("string", "google_maps_api_key", googleMapsApiKey)
        // O mapa e a navegacao (Navigation SDK) leem a chave do manifesto.
        manifestPlaceholders["googleMapsApiKey"] = googleMapsApiKey
        // NAV_SIMULATE=true faz o carro andar sozinho pela rota (teste no emulador).
        resValue("string", "navigation_simulate", localConfig("NAV_SIMULATE", "false"))
        // Onde o vendedor e guiado: app (padrao, dentro do app pelo Navigation SDK,
        // cobrado por destino) ou maps (abre o app Google Maps). Sem chave, o app
        // avisa e segue com a ordem da rota e a distancia em linha reta.
        resValue("string", "navigation_mode", localConfig("NAV_MODE", "app"))
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = true
    }

    buildFeatures {
        compose = true
    }

    // Lint no CI: erro novo derruba o build. Os avisos antigos ficam na linha de
    // base (lint-baseline.xml), gerada pelo workflow "Gravar capturas" com a tag
    // [gravar-base-lint]; o que aparecer depois dela precisa ser corrigido.
    lint {
        baseline = file("lint-baseline.xml")
        abortOnError = true
        checkReleaseBuilds = true
        htmlReport = true
        xmlReport = true
    }

    packaging {
        resources {
            excludes += setOf(
                "META-INF/DEPENDENCIES",
                "META-INF/LICENSE",
                "META-INF/LICENSE.txt",
                "META-INF/NOTICE",
                "META-INF/NOTICE.txt",
                "META-INF/INDEX.LIST",
                "META-INF/io.netty.versions.properties"
            )
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

kapt {
    correctErrorTypes = true
    arguments {
        // Esquema do banco no Git: o CI confere que cada mudanca no banco tem
        // migracao e esquema novo (app/schemas).
        arg("room.schemaLocation", "$projectDir/schemas")
    }
}

// O Robolectric baixaria o jar do Android no meio do teste, e uma falha de rede
// derrubava o CI. Aqui quem baixa e o Gradle, com cache, e o teste roda sem internet.
val robolectricAndroid = configurations.create("robolectricAndroid") {
    isCanBeConsumed = false
    isTransitive = false
}
val robolectricJars = tasks.register<Sync>("robolectricJars") {
    from(robolectricAndroid)
    into(layout.buildDirectory.dir("robolectric"))
}

// O Paparazzi renderiza as telas com o layoutlib dentro do JVM de testes.
tasks.withType<Test>().configureEach {
    maxHeapSize = "1g"
    inputs.files(robolectricJars)
    systemProperty("robolectric.offline", "true")
    systemProperty(
        "robolectric.dependency.dir",
        layout.buildDirectory.dir("robolectric").get().asFile.absolutePath
    )
    // O relatorio HTML do Paparazzi 2.0 usa uma classe que so existe no Gradle 9.
    // Os resultados continuam em XML (build/test-results).
    reports.html.required.set(false)
}

// O Navigation SDK ja traz o Maps SDK; o play-services-maps nao pode entrar junto.
configurations.configureEach {
    exclude(group = "com.google.android.gms", module = "play-services-maps")
}

dependencies {
    implementation(project(":shared"))

    // ===== Core Android =====
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.6")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.6")
    implementation("androidx.activity:activity-compose:1.9.2")

    // ===== Compose =====
    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.constraintlayout:constraintlayout:2.2.0")
    debugImplementation("androidx.compose.ui:ui-tooling")

    // ===== Navigation =====
    implementation("androidx.navigation:navigation-compose:2.7.7")

    // ===== Room =====
    implementation("androidx.room:room-runtime:2.8.5")
    implementation("androidx.room:room-ktx:2.8.5")
    kapt("androidx.room:room-compiler:2.8.5")

    // ===== Hilt =====
    implementation("com.google.dagger:hilt-android:2.58")
    kapt("com.google.dagger:hilt-compiler:2.58")
    implementation("androidx.hilt:hilt-navigation-compose:1.2.0")

    // ===== Fila de envio (tenta de novo quando houver internet) =====
    implementation("androidx.work:work-runtime-ktx:2.11.2")

    // ===== Fotos da visita (orientacao da camera ao comprimir) =====
    implementation("androidx.exifinterface:exifinterface:1.4.2")

    // ===== DataStore =====
    implementation("androidx.datastore:datastore-preferences:1.1.1")

    // ===== Mapas e localizacao =====
    // Navigation SDK do Google: navegacao guiada e o mapa (ja inclui o Maps SDK).
    implementation("com.google.android.libraries.navigation:navigation:7.9.1")
    implementation("com.google.android.gms:play-services-location:21.3.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.7.3")

    // ===== Desugaring =====
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs_nio:2.1.5")

    // ===== Testes =====
    testImplementation("junit:junit:4.13.2")
    // Worker da fila de envio no JVM, sem emulador.
    testImplementation("androidx.work:work-testing:2.11.2")
    testImplementation("androidx.test:core:1.6.1")
    testImplementation("org.robolectric:robolectric:4.16")
    // Android 14 (sdk = [34] nos testes) na versao que o Robolectric 4.16 procura.
    // Ao trocar o Robolectric ou o sdk, atualize aqui: a versao esta no
    // DefaultSdkProvider do Robolectric.
    robolectricAndroid("org.robolectric:android-all-instrumented:14-robolectric-10818077-i7")
}
