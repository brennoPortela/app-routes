import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.kapt")
    id("dagger.hilt.android.plugin")
    id("com.google.dagger.hilt.android")
    id("app.cash.paparazzi")
}

// O google-services.json fica fora do Git. Sem ele (no workflow do iOS, por
// exemplo), o projeto raiz nao registra o plugin do Google Services e o :app
// segue sem ele; com o arquivo, o build do app continua igual.
if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
}

val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) {
        file.inputStream().use(::load)
    }
}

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
        // Calculo de rota: google (padrao) ou simulado. A chave do Google
        // vem do local.properties ate o backend definir como entrega-la.
        val googleMapsApiKey = localProperties.getProperty("GOOGLE_MAPS_API_KEY", "")
        resValue("string", "routes_provider", localProperties.getProperty("ROUTES_PROVIDER", "google"))
        resValue("string", "google_maps_api_key", googleMapsApiKey)
        // O mapa e a navegacao (Navigation SDK) leem a chave do manifesto.
        manifestPlaceholders["googleMapsApiKey"] = googleMapsApiKey
        // NAV_SIMULATE=true faz o carro andar sozinho pela rota (teste no emulador).
        resValue("string", "navigation_simulate", localProperties.getProperty("NAV_SIMULATE", "false"))
        // Onde o vendedor e guiado: maps (padrao, abre o app Google Maps, sem custo)
        // ou app (dentro do app, pelo Navigation SDK, cobrado por destino).
        resValue("string", "navigation_mode", localProperties.getProperty("NAV_MODE", "maps"))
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
}

// O Paparazzi renderiza as telas com o layoutlib dentro do JVM de testes.
tasks.withType<Test>().configureEach {
    maxHeapSize = "1g"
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

    // ===== DataStore =====
    implementation("androidx.datastore:datastore-preferences:1.1.1")

    // ===== Mapas e localizacao =====
    // Navigation SDK do Google: navegacao guiada e o mapa (ja inclui o Maps SDK).
    implementation("com.google.android.libraries.navigation:navigation:7.9.1")
    implementation("com.google.android.gms:play-services-location:21.3.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.7.3")

    // ===== Firebase (APENAS UMA BOM) =====
    implementation(platform("com.google.firebase:firebase-bom:33.5.1"))
    implementation("com.google.firebase:firebase-auth-ktx")
    implementation("com.google.firebase:firebase-database-ktx")
    implementation("com.google.firebase:firebase-firestore-ktx") // se precisar
    implementation("com.google.firebase:firebase-functions-ktx")

    // ===== Desugaring =====
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs_nio:2.1.5")

    // ===== Testes =====
    testImplementation("junit:junit:4.13.2")
}
