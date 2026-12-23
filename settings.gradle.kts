pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.PREFER_PROJECT)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "VendedoresMinum"
include(":app")
include(":shared")
// Backend proprio (Kotlin/Ktor): o app fala com ele, ele fala com o Odoo.
include(":backend")
