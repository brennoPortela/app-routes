// Backend proprio do app (servidor Kotlin/Ktor). O app fala so com ele; so ele
// fala com o Odoo e so ele conhece a chave de API (variaveis de ambiente).
// Ver backend/README.md.
plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.kotlin.plugin.serialization")
    application
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

application {
    mainClass.set("com.xateenergia.vendedoresminum.backend.MainKt")
}

dependencies {
    implementation(libs.ktor.server.core)
    implementation(libs.ktor.server.cio)
    implementation(libs.ktor.server.content.negotiation)
    implementation(libs.ktor.server.auth)
    implementation(libs.ktor.server.status.pages)
    implementation(libs.ktor.serialization.json)
    implementation(libs.ktor.client.core)
    implementation(libs.ktor.client.cio)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.logback.classic)

    testImplementation(kotlin("test"))
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.ktor.client.mock)
    testImplementation(libs.ktor.server.test.host)
}

tasks.test {
    useJUnit()
}

// Teste manual: faz o login no Odoo, mostra o uid e confere um cliente.
// Com --postar-nota-de-teste posta uma nota, mas recusa a base de producao.
//   ./gradlew :backend:conferirOdoo --args="--cliente 123"
tasks.register<JavaExec>("conferirOdoo") {
    group = "odoo"
    description = "Confere o login no Odoo e um cliente (ver backend/README.md)."
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("com.xateenergia.vendedoresminum.backend.tools.ConferirOdooKt")
    workingDir = projectDir
}
