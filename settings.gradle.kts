rootProject.name = "kcollator"

pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

@Suppress("UnstableApiUsage")
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.PREFER_SETTINGS)
    repositories {
        google()
        mavenCentral()
        // Kotlin JS/Wasm resolves Node.js and Yarn from these Ivy layouts, which are
        // not published to Maven Central. Under PREFER_SETTINGS the repos added by
        // the Kotlin plugin are ignored, so declare them explicitly here
        // (https://youtrack.jetbrains.com/issue/KT-68533).
        ivy("https://nodejs.org/dist/") {
            name = "Node Distributions at https://nodejs.org/dist/"
            patternLayout {
                artifact("v[revision]/[artifact](-v[revision]-[classifier]).[ext]")
            }
            metadataSources { artifact() }
            content { includeModule("org.nodejs", "node") }
        }
        ivy("https://github.com/yarnpkg/yarn/releases/download") {
            name = "Yarn Distributions at https://github.com/yarnpkg/yarn/releases/download"
            patternLayout {
                artifact("v[revision]/[artifact](-v[revision]).[ext]")
            }
            metadataSources { artifact() }
            content { includeModule("com.yarnpkg", "yarn") }
        }
    }
}
