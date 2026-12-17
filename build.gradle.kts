buildscript {
    repositories {
        google()
        mavenCentral()
    }

    dependencies {
        classpath("com.android.tools.build:gradle:8.13.2")
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.3.21")
        classpath("org.jetbrains.kotlin:kotlin-serialization:2.3.21")
        // Kotlin 2: o compilador do Compose virou plugin do proprio Kotlin.
        classpath("org.jetbrains.kotlin:compose-compiler-gradle-plugin:2.3.21")
        classpath("org.jetbrains.compose:compose-gradle-plugin:1.10.3")
        classpath("com.google.dagger:hilt-android-gradle-plugin:2.58")
        // Capturas de tela das telas Compose no JVM, sem emulador (so testes).
        classpath("app.cash.paparazzi:paparazzi-gradle-plugin:2.0.0-alpha04")
    }
}
